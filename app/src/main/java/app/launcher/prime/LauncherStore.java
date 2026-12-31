package app.launcher.prime;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LauncherStore {
    private static final String PREFS = "launcher_store";
    private static final String KEY_HIDDEN = "hidden_apps";
    private static final String KEY_SHORTCUTS = "shortcuts";
    private static final String KEY_FOLDERS = "folders";
    private static final String KEY_ORDER = "order"; // top-level item keys
    private static final String KEY_HOME_APPS = "home_apps";
    private static final String KEY_WALLPAPER_MODE = "wallpaper_mode";
    private static final String KEY_HIDDEN_WALLPAPER_FOLDERS = "hidden_wallpaper_folders";
    private static final String KEY_CLOCK_POSITION = "clock_position";
    private static final String KEY_CLOCK_24H = "clock_24h";
    private static final String KEY_SHOW_CLOCK_DATE = "show_clock_date";
    private static final String KEY_CLOCK_SIZE = "clock_size";
    private static final String KEY_SHOW_CLOCK = "show_clock";
    private static final String KEY_SHOW_BATTERY = "show_battery";
    private static final String KEY_SHOW_RAM = "show_ram";
    private static final String KEY_SHOW_STORAGE = "show_storage";
    private static final String KEY_HOME_TEXT_COLOR = "home_text_color";
    private static final String KEY_DATE_FORMAT = "date_format";
    public static final String DEFAULT_DATE_FORMAT = "EEE, dd MMM yyyy";
    public static final String HOME_TEXT_COLOR_AUTO = "auto";
    public static final String HOME_TEXT_COLOR_LIGHT = "light";
    public static final String HOME_TEXT_COLOR_DARK = "dark";
    public static final String WALLPAPER_MODE_CROP = "crop";
    public static final String WALLPAPER_MODE_STRETCH = "stretch";
    public static final String CLOCK_POS_TOP = "top";
    public static final String CLOCK_POS_MIDDLE = "middle";
    public static final String CLOCK_POS_BOTTOM = "bottom";
    public static final String CLOCK_SIZE_SMALL = "small";
    public static final String CLOCK_SIZE_NORMAL = "normal";
    public static final String CLOCK_SIZE_LARGE = "large";

    // Weather
    private static final String KEY_SHOW_WEATHER = "show_weather";
    private static final String KEY_WEATHER_CITY = "weather_city";
    private static final String KEY_WEATHER_TEMP = "weather_temp";
    private static final String KEY_WEATHER_UPDATED = "weather_updated";
    private static final String KEY_WEATHER_CONDITION = "weather_condition";

    private final SharedPreferences prefs;

    public LauncherStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public Set<String> getHidden() {
        return new HashSet<>(prefs.getStringSet(KEY_HIDDEN, new HashSet<String>()));
    }

    public boolean isHidden(String componentKey) {
        return getHidden().contains(componentKey);
    }

    public void setHidden(String componentKey, boolean hidden) {
        Set<String> set = getHidden();
        if (hidden) set.add(componentKey);
        else set.remove(componentKey);
        prefs.edit().putStringSet(KEY_HIDDEN, set).apply();
    }

    public void unhide(String componentKey) {
        setHidden(componentKey, false);
    }

    // Shortcuts: digit '1'-'9' -> component key
    public String getShortcut(int digit) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_SHORTCUTS, "{}"));
            return obj.optString(String.valueOf(digit), null);
        } catch (JSONException e) {
            return null;
        }
    }

    public Map<Integer, String> getAllShortcuts() {
        Map<Integer, String> map = new LinkedHashMap<>();
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_SHORTCUTS, "{}"));
            for (int d = 1; d <= 9; d++) {
                String v = obj.optString(String.valueOf(d), null);
                if (v != null && !v.isEmpty()) map.put(d, v);
            }
        } catch (JSONException ignored) {
        }
        return map;
    }

    public void setShortcut(int digit, String componentKey) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_SHORTCUTS, "{}"));
            if (componentKey == null || componentKey.isEmpty()) {
                obj.remove(String.valueOf(digit));
            } else {
                obj.put(String.valueOf(digit), componentKey);
            }
            prefs.edit().putString(KEY_SHORTCUTS, obj.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public int findShortcutDigitForApp(String componentKey) {
        for (int d = 1; d <= 9; d++) {
            String v = getShortcut(d);
            if (componentKey != null && componentKey.equals(v)) return d;
        }
        return -1;
    }

    public String getWallpaperMode() {
        String mode = prefs.getString(KEY_WALLPAPER_MODE, WALLPAPER_MODE_CROP);
        if (WALLPAPER_MODE_STRETCH.equals(mode)) return WALLPAPER_MODE_STRETCH;
        return WALLPAPER_MODE_CROP;
    }

    public void setWallpaperMode(String mode) {
        if (!WALLPAPER_MODE_STRETCH.equals(mode)) mode = WALLPAPER_MODE_CROP;
        prefs.edit().putString(KEY_WALLPAPER_MODE, mode).apply();
    }

    public String getClockPosition() {
        String pos = prefs.getString(KEY_CLOCK_POSITION, CLOCK_POS_TOP);
        if (CLOCK_POS_MIDDLE.equals(pos) || CLOCK_POS_BOTTOM.equals(pos)) return pos;
        return CLOCK_POS_TOP;
    }

    public void setClockPosition(String pos) {
        if (!CLOCK_POS_MIDDLE.equals(pos) && !CLOCK_POS_BOTTOM.equals(pos)) {
            pos = CLOCK_POS_TOP;
        }
        prefs.edit().putString(KEY_CLOCK_POSITION, pos).apply();
    }

    public boolean isClock24h() {
        return prefs.getBoolean(KEY_CLOCK_24H, true);
    }

    public void setClock24h(boolean value) {
        prefs.edit().putBoolean(KEY_CLOCK_24H, value).apply();
    }

    public boolean isShowClockDate() {
        return prefs.getBoolean(KEY_SHOW_CLOCK_DATE, true);
    }

    public void setShowClockDate(boolean value) {
        prefs.edit().putBoolean(KEY_SHOW_CLOCK_DATE, value).apply();
    }

    public String getClockSize() {
        String size = prefs.getString(KEY_CLOCK_SIZE, CLOCK_SIZE_NORMAL);
        if (CLOCK_SIZE_SMALL.equals(size) || CLOCK_SIZE_LARGE.equals(size)) return size;
        return CLOCK_SIZE_NORMAL;
    }

    public void setClockSize(String size) {
        if (!CLOCK_SIZE_SMALL.equals(size) && !CLOCK_SIZE_LARGE.equals(size)) {
            size = CLOCK_SIZE_NORMAL;
        }
        prefs.edit().putString(KEY_CLOCK_SIZE, size).apply();
    }

    public boolean isShowClock() {
        return prefs.getBoolean(KEY_SHOW_CLOCK, true);
    }

    public void setShowClock(boolean value) {
        prefs.edit().putBoolean(KEY_SHOW_CLOCK, value).apply();
    }

    public boolean isShowBattery() {
        return prefs.getBoolean(KEY_SHOW_BATTERY, false);
    }

    public void setShowBattery(boolean value) {
        prefs.edit().putBoolean(KEY_SHOW_BATTERY, value).apply();
    }

    public boolean isShowRam() {
        return prefs.getBoolean(KEY_SHOW_RAM, false);
    }

    public void setShowRam(boolean value) {
        prefs.edit().putBoolean(KEY_SHOW_RAM, value).apply();
    }

    public boolean isShowStorage() {
        return prefs.getBoolean(KEY_SHOW_STORAGE, false);
    }

    public void setShowStorage(boolean value) {
        prefs.edit().putBoolean(KEY_SHOW_STORAGE, value).apply();
    }

    public boolean isShowWeather() {
        return prefs.getBoolean(KEY_SHOW_WEATHER, false);
    }

    public void setShowWeather(boolean value) {
        prefs.edit().putBoolean(KEY_SHOW_WEATHER, value).apply();
    }

    public String getWeatherCity() {
        return prefs.getString(KEY_WEATHER_CITY, "");
    }

    public void setWeatherCity(String city) {
        prefs.edit().putString(KEY_WEATHER_CITY, city == null ? "" : city).apply();
    }

    public float getWeatherTemp() {
        return prefs.getFloat(KEY_WEATHER_TEMP, 0f);
    }

    public void setWeatherTemp(float temp) {
        prefs.edit().putFloat(KEY_WEATHER_TEMP, temp).apply();
    }

    public long getWeatherUpdated() {
        return prefs.getLong(KEY_WEATHER_UPDATED, 0L);
    }

    public void setWeatherUpdated(long time) {
        prefs.edit().putLong(KEY_WEATHER_UPDATED, time).apply();
    }

    public String getWeatherCondition() {
        return prefs.getString(KEY_WEATHER_CONDITION, "");
    }

    public void setWeatherCondition(String condition) {
        prefs.edit().putString(KEY_WEATHER_CONDITION, condition == null ? "" : condition).apply();
    }

    public String getHomeTextColorMode() {
        String mode = prefs.getString(KEY_HOME_TEXT_COLOR, HOME_TEXT_COLOR_AUTO);
        if (HOME_TEXT_COLOR_LIGHT.equals(mode) || HOME_TEXT_COLOR_DARK.equals(mode)) return mode;
        return HOME_TEXT_COLOR_AUTO;
    }

    public void setHomeTextColorMode(String mode) {
        if (!HOME_TEXT_COLOR_LIGHT.equals(mode) && !HOME_TEXT_COLOR_DARK.equals(mode)) {
            mode = HOME_TEXT_COLOR_AUTO;
        }
        prefs.edit().putString(KEY_HOME_TEXT_COLOR, mode).apply();
    }

    public String getDateFormat() {
        String fmt = prefs.getString(KEY_DATE_FORMAT, DEFAULT_DATE_FORMAT);
        if (fmt == null || fmt.trim().isEmpty()) return DEFAULT_DATE_FORMAT;
        return fmt;
    }

    public void setDateFormat(String format) {
        if (format == null || format.trim().isEmpty()) format = DEFAULT_DATE_FORMAT;
        prefs.edit().putString(KEY_DATE_FORMAT, format.trim()).apply();
    }

    public Set<String> getHiddenWallpaperFolders() {
        return new HashSet<>(prefs.getStringSet(KEY_HIDDEN_WALLPAPER_FOLDERS, new HashSet<String>()));
    }

    public void setHiddenWallpaperFolders(Set<String> folders) {
        prefs.edit().putStringSet(KEY_HIDDEN_WALLPAPER_FOLDERS, new HashSet<>(folders)).apply();
    }

    public boolean isWallpaperFolderHidden(String bucketId) {
        if (bucketId == null) return false;
        return getHiddenWallpaperFolders().contains(bucketId);
    }

    public void setWallpaperFolderHidden(String bucketId, boolean hidden) {
        if (bucketId == null) return;
        Set<String> set = getHiddenWallpaperFolders();
        if (hidden) set.add(bucketId);
        else set.remove(bucketId);
        prefs.edit().putStringSet(KEY_HIDDEN_WALLPAPER_FOLDERS, set).apply();
    }

    // Folders: map folderId -> {name, apps:[keys]}
    public static class FolderData {
        public String id;
        public String name;
        public List<String> apps = new ArrayList<>();
    }

    public List<FolderData> getFolders() {
        List<FolderData> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(prefs.getString(KEY_FOLDERS, "{}"));
            JSONArray order = root.optJSONArray("order");
            if (order != null) {
                for (int i = 0; i < order.length(); i++) {
                    String id = order.optString(i, null);
                    if (id == null) continue;
                    JSONObject f = root.optJSONObject(id);
                    if (f == null) continue;
                    FolderData fd = new FolderData();
                    fd.id = id;
                    fd.name = f.optString("name", "Folder");
                    JSONArray apps = f.optJSONArray("apps");
                    if (apps != null) {
                        for (int j = 0; j < apps.length(); j++) {
                            String k = apps.optString(j, null);
                            if (k != null && !k.isEmpty()) fd.apps.add(k);
                        }
                    }
                    out.add(fd);
                }
            } else {
                // fallback: iterate keys
                Iterator<String> it = root.keys();
                while (it.hasNext()) {
                    String id = it.next();
                    if ("order".equals(id)) continue;
                    JSONObject f = root.optJSONObject(id);
                    if (f == null) continue;
                    FolderData fd = new FolderData();
                    fd.id = id;
                    fd.name = f.optString("name", "Folder");
                    JSONArray apps = f.optJSONArray("apps");
                    if (apps != null) {
                        for (int j = 0; j < apps.length(); j++) {
                            String k = apps.optString(j, null);
                            if (k != null && !k.isEmpty()) fd.apps.add(k);
                        }
                    }
                    out.add(fd);
                }
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    private void saveFolders(List<FolderData> folders) {
        try {
            JSONObject root = new JSONObject();
            JSONArray order = new JSONArray();
            for (FolderData fd : folders) {
                order.put(fd.id);
                JSONObject f = new JSONObject();
                f.put("name", fd.name);
                JSONArray apps = new JSONArray();
                for (String k : fd.apps) apps.put(k);
                f.put("apps", apps);
                root.put(fd.id, f);
            }
            root.put("order", order);
            prefs.edit().putString(KEY_FOLDERS, root.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public FolderData createFolder(String name) {
        List<FolderData> folders = getFolders();
        FolderData fd = new FolderData();
        fd.id = "f_" + System.currentTimeMillis();
        fd.name = name == null || name.trim().isEmpty() ? "Folder" : name.trim();
        folders.add(fd);
        saveFolders(folders);
        return fd;
    }

    public void renameFolder(String folderId, String newName) {
        List<FolderData> folders = getFolders();
        for (FolderData fd : folders) {
            if (fd.id.equals(folderId)) {
                fd.name = newName == null || newName.trim().isEmpty() ? fd.name : newName.trim();
                break;
            }
        }
        saveFolders(folders);
    }

    public void deleteFolder(String folderId) {
        List<FolderData> folders = getFolders();
        for (int i = folders.size() - 1; i >= 0; i--) {
            if (folders.get(i).id.equals(folderId)) {
                folders.remove(i);
                break;
            }
        }
        saveFolders(folders);
        // also remove from order
        List<String> order = getOrder();
        order.remove("folder:" + folderId);
        saveOrder(order);
    }

    public void addAppToFolder(String folderId, String componentKey) {
        List<FolderData> folders = getFolders();
        // remove from any other folder first
        for (FolderData fd : folders) {
            fd.apps.remove(componentKey);
        }
        for (FolderData fd : folders) {
            if (fd.id.equals(folderId)) {
                if (!fd.apps.contains(componentKey)) fd.apps.add(componentKey);
                break;
            }
        }
        saveFolders(folders);
    }

    public void removeAppFromFolder(String folderId, String componentKey) {
        List<FolderData> folders = getFolders();
        for (FolderData fd : folders) {
            if (fd.id.equals(folderId)) {
                fd.apps.remove(componentKey);
                break;
            }
        }
        saveFolders(folders);
    }

    public String findFolderForApp(String componentKey) {
        for (FolderData fd : getFolders()) {
            if (fd.apps.contains(componentKey)) return fd.id;
        }
        return null;
    }

    public FolderData getFolder(String folderId) {
        for (FolderData fd : getFolders()) {
            if (fd.id.equals(folderId)) return fd;
        }
        return null;
    }

    public List<String> getOrder() {
        String raw = prefs.getString(KEY_ORDER, "[]");
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String v = arr.optString(i, null);
                if (v != null && !v.isEmpty()) out.add(v);
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public void saveOrder(List<String> keys) {
        JSONArray arr = new JSONArray();
        for (String k : keys) arr.put(k);
        prefs.edit().putString(KEY_ORDER, arr.toString()).apply();
    }

    // Home quick apps (fixed slots: 0=Left,1=Right,2=Up,3=Back,4=Center; Down opens status bar)
    public List<String> getHomeApps() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HOME_APPS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String v = arr.optString(i, "");
                out.add(v == null ? "" : v);
            }
        } catch (JSONException ignored) {
        }
        while (out.size() < 5) out.add("");
        if (out.size() > 5) out = new ArrayList<>(out.subList(0, 5));
        return out;
    }

    public void setHomeApp(int slot, String componentKey) {
        List<String> apps = getHomeApps();
        if (slot < 0 || slot >= 5) return;
        apps.set(slot, componentKey == null ? "" : componentKey);
        JSONArray arr = new JSONArray();
        for (String v : apps) arr.put(v);
        prefs.edit().putString(KEY_HOME_APPS, arr.toString()).apply();
    }

    public JSONObject exportSettings() throws JSONException {
        JSONObject root = new JSONObject();
        JSONArray hidden = new JSONArray();
        for (String k : getHidden()) hidden.put(k);
        root.put("hidden_apps", hidden);
        root.put("shortcuts", new JSONObject(prefs.getString(KEY_SHORTCUTS, "{}")));
        root.put("home_apps", new JSONArray(prefs.getString(KEY_HOME_APPS, "[]")));
        root.put("clock_position", getClockPosition());
        root.put("clock_24h", isClock24h());
        root.put("show_clock_date", isShowClockDate());
        root.put("clock_size", getClockSize());
        root.put("show_clock", isShowClock());
        root.put("show_battery", isShowBattery());
        root.put("show_ram", isShowRam());
        root.put("show_storage", isShowStorage());
        root.put("show_weather", isShowWeather());
        root.put("weather_city", getWeatherCity());
        root.put("weather_temp", getWeatherTemp());
        root.put("weather_updated", getWeatherUpdated());
        root.put("weather_condition", getWeatherCondition());
        root.put("home_text_color", getHomeTextColorMode());
        root.put("date_format", getDateFormat());
        return root;
    }

    public void importSettings(JSONObject root) {
        if (root == null) return;
        SharedPreferences.Editor editor = prefs.edit();

        JSONArray hiddenArr = root.optJSONArray("hidden_apps");
        if (hiddenArr != null) {
            Set<String> hidden = new HashSet<>();
            for (int i = 0; i < hiddenArr.length(); i++) {
                String v = hiddenArr.optString(i, null);
                if (v != null && !v.isEmpty()) hidden.add(v);
            }
            editor.putStringSet(KEY_HIDDEN, hidden);
        }

        JSONObject shortcuts = root.optJSONObject("shortcuts");
        if (shortcuts != null) {
            editor.putString(KEY_SHORTCUTS, shortcuts.toString());
        }

        JSONArray homeApps = root.optJSONArray("home_apps");
        if (homeApps != null) {
            editor.putString(KEY_HOME_APPS, homeApps.toString());
        }

        String clockPosition = root.optString("clock_position", null);
        if (clockPosition != null && !clockPosition.isEmpty()) {
            editor.putString(KEY_CLOCK_POSITION, clockPosition);
        }
        if (root.has("clock_24h")) {
            editor.putBoolean(KEY_CLOCK_24H, root.optBoolean("clock_24h", true));
        }
        if (root.has("show_clock_date")) {
            editor.putBoolean(KEY_SHOW_CLOCK_DATE, root.optBoolean("show_clock_date", true));
        }
        String clockSize = root.optString("clock_size", null);
        if (clockSize != null && !clockSize.isEmpty()) {
            editor.putString(KEY_CLOCK_SIZE, clockSize);
        }
        if (root.has("show_clock")) {
            editor.putBoolean(KEY_SHOW_CLOCK, root.optBoolean("show_clock", true));
        }
        if (root.has("show_battery")) {
            editor.putBoolean(KEY_SHOW_BATTERY, root.optBoolean("show_battery", false));
        }
        if (root.has("show_ram")) {
            editor.putBoolean(KEY_SHOW_RAM, root.optBoolean("show_ram", false));
        }
        if (root.has("show_storage")) {
            editor.putBoolean(KEY_SHOW_STORAGE, root.optBoolean("show_storage", false));
        }
        String homeTextColor = root.optString("home_text_color", null);
        if (homeTextColor != null && !homeTextColor.isEmpty()) {
            editor.putString(KEY_HOME_TEXT_COLOR, homeTextColor);
        }
        String dateFormat = root.optString("date_format", null);
        if (dateFormat != null && !dateFormat.trim().isEmpty()) {
            editor.putString(KEY_DATE_FORMAT, dateFormat.trim());
        }
        if (root.has("show_weather")) {
            editor.putBoolean(KEY_SHOW_WEATHER, root.optBoolean("show_weather", false));
        }
        if (root.has("weather_city")) {
            editor.putString(KEY_WEATHER_CITY, root.optString("weather_city", ""));
        }
        if (root.has("weather_temp")) {
            editor.putFloat(KEY_WEATHER_TEMP, (float) root.optDouble("weather_temp", 0.0));
        }
        if (root.has("weather_updated")) {
            editor.putLong(KEY_WEATHER_UPDATED, root.optLong("weather_updated", 0L));
        }
        if (root.has("weather_condition")) {
            editor.putString(KEY_WEATHER_CONDITION, root.optString("weather_condition", ""));
        }

        editor.apply();
    }

    public void resetSettings() {
        prefs.edit().clear().apply();
    }
}
