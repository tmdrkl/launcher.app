package app.launcher.prime;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class WeatherFetcher {

    public interface Callback {
        void onResult(float temperature, String condition);
        void onError(String message);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final HandlerThread THREAD;
    private static final Handler BG;

    static {
        THREAD = new HandlerThread("WeatherFetcher");
        THREAD.start();
        BG = new Handler(THREAD.getLooper());
    }

    public static void fetch(String city, Callback callback) {
        final String encodedCity = encode(city == null ? "" : city.trim());
        if (encodedCity.isEmpty()) {
            MAIN.post(() -> callback.onError("No city"));
            return;
        }
        BG.post(() -> {
            try {
                String url = "http://wttr.in/" + encodedCity + "?format=j1";
                String raw = httpGet(url);
                JSONObject root = new JSONObject(raw);
                JSONArray current = root.optJSONArray("current_condition");
                if (current == null || current.length() == 0) {
                    MAIN.post(() -> callback.onError("No weather data"));
                    return;
                }
                JSONObject cc = current.getJSONObject(0);
                float temp = (float) cc.optDouble("temp_C", 0.0);
                String condition = "";
                JSONArray desc = cc.optJSONArray("weatherDesc");
                if (desc != null && desc.length() > 0) {
                    condition = desc.getJSONObject(0).optString("value", "");
                }
                final float resultTemp = temp;
                final String resultCond = condition;
                MAIN.post(() -> callback.onResult(resultTemp, resultCond));
            } catch (Exception e) {
                final String msg = e.getMessage() == null ? "Error" : e.getMessage();
                MAIN.post(() -> callback.onError(msg));
            }
        });
    }

    private static String encode(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8").replace("+", "%20");
        } catch (Exception e) {
            return s;
        }
    }

    private static String httpGet(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent", "PrimeLauncher/1.0");
        try (BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) sb.append(line);
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }
}
