package app.launcher.prime;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/**
 * Reads the system wallpaper and builds a small color palette from it.
 * The palette is applied to the launcher views so the UI matches the wallpaper.
 */
public final class WallpaperTheme {

    private static final int ROLE_NONE = 0;
    private static final int ROLE_TEXT = 1;
    private static final int ROLE_DIM = 2;
    private static final int ROLE_ACCENT = 3;
    private static final int ROLE_PANEL = 4;
    private static final int ROLE_DIVIDER = 5;
    private static final int ROLE_FOCUS = 6;
    private static final int ROLE_BADGE = 7;

    private static Palette palette;
    private static String cachedPaletteKey;
    private static String cachedBgKey;
    private static Bitmap cachedBgBitmap;

    public static final class Palette {
        public int text;
        public int textDim;
        public int accent;
        public int panel;
        public int divider;
        public int focusBg;
        public int focusBorder;
        public int badgeBg;
    }

    private WallpaperTheme() {
    }

    /** Reload the palette from the current system wallpaper and apply it. */
    public static void refreshAndApply(Activity activity) {
        refresh(activity);
        apply(activity);
    }

    /** Reload the palette from the current system wallpaper. */
    public static void refresh(Context context) {
        String key = paletteKey(context);
        if (key != null && key.equals(cachedPaletteKey) && palette != null) return;
        palette = loadPalette(context);
        cachedPaletteKey = key;
    }

    private static String paletteKey(Context context) {
        try {
            java.io.File file = new java.io.File(context.getApplicationContext().getFilesDir(), "wallpaper.img");
            if (file.exists() && file.length() > 0) {
                return "local|" + file.lastModified() + "|" + file.length();
            }
        } catch (Throwable ignored) {
        }
        return "system";
    }

    /** Apply the current palette to an activity's view tree. */
    public static void apply(Activity activity) {
        View root = activity.getWindow().getDecorView();
        tintTree(activity, root);
        clearWallpaperBlockers(activity, root);
        applyLocalWallpaperBackground(activity);
    }

    private static void applyLocalWallpaperBackground(Activity activity) {
        try {
            java.io.File file = new java.io.File(activity.getFilesDir(), "wallpaper.img");
            if (!file.exists() || file.length() <= 0) {
                cachedBgKey = null;
                cachedBgBitmap = null;
                return;
            }
            LauncherStore store = new LauncherStore(activity);
            String mode = store.getWallpaperMode();
            int sw = activity.getResources().getDisplayMetrics().widthPixels;
            int sh = activity.getResources().getDisplayMetrics().heightPixels;
            String key = file.getAbsolutePath() + "|" + file.lastModified() + "|" + file.length() + "|" + mode + "|" + sw + "x" + sh;
            if (!key.equals(cachedBgKey) || cachedBgBitmap == null) {
                android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeFile(file.getAbsolutePath());
                if (bmp == null) return;
                cachedBgBitmap = buildWallpaperBitmap(bmp, mode, sw, sh);
                cachedBgKey = key;
            }
            if (cachedBgBitmap != null) {
                activity.getWindow().setBackgroundDrawable(new BitmapDrawable(activity.getResources(), cachedBgBitmap));
            }
        } catch (Throwable ignored) {
        }
    }

    private static Bitmap buildWallpaperBitmap(Bitmap bmp, String mode, int sw, int sh) {
        if (sw <= 0 || sh <= 0) return bmp;
        if (LauncherStore.WALLPAPER_MODE_STRETCH.equals(mode)) {
            if (bmp.getWidth() == sw && bmp.getHeight() == sh) return bmp;
            return Bitmap.createScaledBitmap(bmp, sw, sh, true);
        }
        float scale = Math.max((float) sw / (float) bmp.getWidth(), (float) sh / (float) bmp.getHeight());
        int dw = Math.max(sw, Math.round(bmp.getWidth() * scale));
        int dh = Math.max(sh, Math.round(bmp.getHeight() * scale));
        Bitmap scaled = (dw == bmp.getWidth() && dh == bmp.getHeight()) ? bmp : Bitmap.createScaledBitmap(bmp, dw, dh, true);
        int x = Math.max(0, (dw - sw) / 2);
        int y = Math.max(0, (dh - sh) / 2);
        int cw = Math.min(sw, scaled.getWidth() - x);
        int ch = Math.min(sh, scaled.getHeight() - y);
        if (cw <= 0 || ch <= 0) return scaled;
        if (x == 0 && y == 0 && cw == scaled.getWidth() && ch == scaled.getHeight()) return scaled;
        return Bitmap.createBitmap(scaled, x, y, cw, ch);
    }

    private static void clearWallpaperBlockers(Activity activity, View root) {
        activity.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        clearOpaqueBackground(root);
        View content = root.findViewById(android.R.id.content);
        if (content != null) {
            View v = content;
            while (v != null && v != root) {
                clearOpaqueBackground(v);
                if (v.getParent() instanceof View) v = (View) v.getParent();
                else break;
            }
        }
    }

    private static void clearOpaqueBackground(View view) {
        Drawable bg = view.getBackground();
        if (bg instanceof ColorDrawable) {
            int color = ((ColorDrawable) bg).getColor();
            if (Color.alpha(color) > 0) {
                Object tag = view.getTag(R.id.theme_bg_role);
                if (tag instanceof Integer) return; // already themed by us
                view.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }
        }
    }

    /** Apply the current palette to one view and its children. */
    public static void tintTree(Context context, View view) {
        if (view == null) return;
        tintView(context, view, getPalette(context));
    }

    private static Palette getPalette(Context context) {
        if (palette == null) palette = loadPalette(context);
        return palette;
    }

    private static Palette loadPalette(Context context) {
        int primary = 0xFF101C2C;
        float avgLum = 0.15f;
        try {
            Drawable d = null;
            java.io.File file = new java.io.File(context.getApplicationContext().getFilesDir(), "wallpaper.img");
            if (file.exists() && file.length() > 0) {
                d = Drawable.createFromPath(file.getAbsolutePath());
            }
            if (d == null) {
                d = WallpaperManager.getInstance(context.getApplicationContext()).getDrawable();
            }
            int[] sample = sampleColors(d);
            primary = sample[0];
            avgLum = sample[1] / 255f;
        } catch (Throwable ignored) {
        }
        return buildPalette(primary, avgLum);
    }

    private static int[] sampleColors(Drawable d) {
        final int n = 24;
        final int[] counts = new int[512];
        final int[] sr = new int[512];
        final int[] sg = new int[512];
        final int[] sb = new int[512];
        long lumSum = 0;
        int total = 0;

        Bitmap bmp = null;
        Bitmap temp = null;
        try {
            if (d instanceof BitmapDrawable) {
                bmp = ((BitmapDrawable) d).getBitmap();
            }
            if (bmp == null && d != null) {
                temp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(temp);
                d.setBounds(0, 0, n, n);
                d.draw(canvas);
                bmp = temp;
            }
        } catch (Throwable ignored) {
        }

        if (bmp != null && bmp.getWidth() > 0 && bmp.getHeight() > 0) {
            int bw = bmp.getWidth();
            int bh = bmp.getHeight();
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    int px = bmp.getPixel(x * bw / n, y * bh / n);
                    int r = Color.red(px);
                    int g = Color.green(px);
                    int b = Color.blue(px);
                    lumSum += (299 * r + 587 * g + 114 * b) / 1000;
                    int key = ((r >> 5) << 6) | ((g >> 5) << 3) | (b >> 5);
                    counts[key]++;
                    sr[key] += r;
                    sg[key] += g;
                    sb[key] += b;
                    total++;
                }
            }
        }
        if (temp != null) temp.recycle();
        if (total == 0) return new int[] { 0xFF101C2C, 38 };

        int best = 0;
        for (int i = 1; i < 512; i++) {
            if (counts[i] > counts[best]) best = i;
        }
        int primary = Color.rgb(sr[best] / counts[best], sg[best] / counts[best], sb[best] / counts[best]);
        int avgLum = (int) (lumSum / total);
        return new int[] { primary, avgLum };
    }

    private static Palette buildPalette(int primary, float avgLum) {
        Palette p = new Palette();
        boolean dark = avgLum < 0.55f;

        float[] hsv = new float[3];
        Color.colorToHSV(primary, hsv);
        float hue = hsv[0];
        float sat = hsv[1];

        if (dark) {
            p.text = blend(0xFFFFFFFF, primary, 0.10f);
            p.textDim = withAlpha(p.text, 0xC0);
            p.panel = withAlpha(blend(primary, 0xFF000000, 0.55f), 0xCC);
            p.badgeBg = blend(primary, 0xFF000000, 0.55f);
        } else {
            p.text = blend(0xFF000000, primary, 0.10f);
            p.textDim = withAlpha(p.text, 0xC0);
            p.panel = withAlpha(blend(primary, 0xFFFFFFFF, 0.55f), 0xCC);
            p.badgeBg = blend(primary, 0xFFFFFFFF, 0.55f);
        }
        p.divider = withAlpha(p.text, 0x33);

        if (sat < 0.08f) {
            // Gray wallpaper: use a plain blue accent.
            p.accent = dark ? 0xFF7AB8FF : 0xFF1F5FA8;
        } else {
            float accentSat = Math.max(sat, 0.55f);
            float accentVal = dark ? 0.90f : 0.55f;
            p.accent = Color.HSVToColor(new float[] { hue, accentSat, accentVal });
        }
        p.focusBg = withAlpha(p.accent, 0x66);
        p.focusBorder = p.accent;
        return p;
    }

    private static void tintView(Context ctx, View v, Palette p) {
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            int role = textRole(ctx, v, tv.getTextColors());
            if (role != ROLE_NONE) {
                tv.setTextColor(colorFor(role, p));
            }
        }

        Drawable bg = v.getBackground();
        if (bg != null) {
            int role = bgRole(ctx, v, bg);
            if (role != ROLE_NONE) {
                Drawable newBg = bgFor(ctx, role, p);
                if (newBg != null) v.setBackgroundDrawable(newBg);
            }
        }

        if (v instanceof ListView) {
            ListView lv = (ListView) v;
            lv.setDivider(new ColorDrawable(p.divider));
            lv.setSelector(bgFor(ctx, ROLE_FOCUS, p));
        }

        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                tintView(ctx, g.getChildAt(i), p);
            }
        }
    }

    private static int textRole(Context ctx, View v, ColorStateList csl) {
        Object tag = v.getTag(R.id.theme_role);
        if (tag instanceof Integer) return (Integer) tag;
        int role = ROLE_TEXT;
        if (csl != null) {
            int c = csl.getDefaultColor();
            if (matchesColor(ctx, c, R.color.app_accent)) role = ROLE_ACCENT;
            else if (matchesColor(ctx, c, R.color.app_text_dim)) role = ROLE_DIM;
            else if (matchesColor(ctx, c, R.color.app_text)
                    || matchesColor(ctx, c, R.color.app_title)
                    || matchesColor(ctx, c, R.color.app_softkey_text)) role = ROLE_TEXT;
        }
        v.setTag(R.id.theme_role, role);
        return role;
    }

    private static int bgRole(Context ctx, View v, Drawable bg) {
        Object tag = v.getTag(R.id.theme_bg_role);
        if (tag instanceof Integer) return (Integer) tag;
        int role = ROLE_NONE;
        if (bg instanceof StateListDrawable) {
            role = ROLE_FOCUS;
        } else if (bg instanceof ColorDrawable) {
            int c = ((ColorDrawable) bg).getColor();
            if (c == 0x66000000) role = ROLE_PANEL;
            else if (matchesColor(ctx, c, R.color.app_divider)) role = ROLE_DIVIDER;
            else if (matchesColor(ctx, c, R.color.app_bg_top) || matchesColor(ctx, c, R.color.app_panel)) role = ROLE_BADGE;
        }
        v.setTag(R.id.theme_bg_role, role);
        return role;
    }

    private static int colorFor(int role, Palette p) {
        switch (role) {
            case ROLE_ACCENT: return p.accent;
            case ROLE_DIM: return p.textDim;
            case ROLE_TEXT:
            default: return p.text;
        }
    }

    private static Drawable bgFor(Context ctx, int role, Palette p) {
        switch (role) {
            case ROLE_PANEL: return new ColorDrawable(p.panel);
            case ROLE_DIVIDER: return new ColorDrawable(p.divider);
            case ROLE_BADGE: return new ColorDrawable(p.badgeBg);
            case ROLE_FOCUS: return focusSelector(ctx, p);
            default: return null;
        }
    }

    private static StateListDrawable focusSelector(Context ctx, Palette p) {
        int radius = dp(ctx, 8);
        int stroke = dp(ctx, 2);
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[] { android.R.attr.state_focused },
                roundRect(radius, stroke, p.focusBorder, p.focusBg));
        sld.addState(new int[] { android.R.attr.state_pressed },
                roundRect(radius, stroke, p.focusBorder, withAlpha(p.accent, 0x88)));
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.TRANSPARENT);
        normal.setCornerRadius(radius);
        sld.addState(android.util.StateSet.WILD_CARD, normal);
        return sld;
    }

    private static GradientDrawable roundRect(int radius, int stroke, int border, int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        g.setStroke(stroke, border);
        return g;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(ctx.getResources().getDisplayMetrics().density * value);
    }

    private static boolean matchesColor(Context ctx, int color, int resId) {
        return (color & 0xFFFFFF) == (ContextCompat.getColor(ctx, resId) & 0xFFFFFF);
    }

    private static int blend(int c1, int c2, float t) {
        int r = Math.round(Color.red(c1) * (1f - t) + Color.red(c2) * t);
        int g = Math.round(Color.green(c1) * (1f - t) + Color.green(c2) * t);
        int b = Math.round(Color.blue(c1) * (1f - t) + Color.blue(c2) * t);
        return Color.rgb(r, g, b);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0xFFFFFF) | ((alpha & 0xFF) << 24);
    }
}
