package app.launcher.prime;

import android.app.Activity;
import android.view.ContextThemeWrapper;

import androidx.appcompat.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity implements AppGridAdapter.Listener {

    private LauncherStore store;
    private RecyclerView grid;
    private AppGridAdapter adapter;
    private TextView titleText;
    private TextView subtitleText;
    private TextView emptyText;
    private TextView leftSoftkey;
    private TextView centerSoftkey;
    private TextView rightSoftkey;

    private LinearLayout homeContainer;
    private LinearLayout menuContainer;
    private TextView homeClock;
    private TextView homeDate;
    private android.widget.ImageView leftSoftkeyIcon;
    private android.widget.ImageView centerSoftkeyIcon;

    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            clockHandler.postDelayed(this, 30_000);
        }
    };

    private boolean showingHome = true;
    private long lastDialogOpenMs = 0;
    private static final long DIALOG_GUARD_MS = 1200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
        setContentView(R.layout.activity_main);

        store = new LauncherStore(this);

        grid = findViewById(R.id.appGrid);
        titleText = findViewById(R.id.titleText);
        subtitleText = findViewById(R.id.subtitleText);
        emptyText = findViewById(R.id.emptyText);
        leftSoftkey = findViewById(R.id.leftSoftkey);
        centerSoftkey = findViewById(R.id.centerSoftkey);
        rightSoftkey = findViewById(R.id.rightSoftkey);

        homeContainer = findViewById(R.id.homeContainer);
        menuContainer = findViewById(R.id.menuContainer);
        homeClock = findViewById(R.id.homeClock);
        homeDate = findViewById(R.id.homeDate);
        leftSoftkeyIcon = findViewById(R.id.leftSoftkeyIcon);
        centerSoftkeyIcon = findViewById(R.id.centerSoftkeyIcon);

        adapter = new AppGridAdapter(this);
        grid.setLayoutManager(new GridLayoutManager(this, 3));
        grid.setAdapter(adapter);
        grid.setItemAnimator(null);

        leftSoftkey.setOnClickListener(v -> {
            if (showingHome) {
                String key = getHomeAppSlot(4);
                if (key != null && !key.isEmpty()) launchByComponentKey(key);
            } else {
                onLeftSoftkey();
            }
        });
        leftSoftkeyIcon.setOnClickListener(v -> {
            if (showingHome) {
                String key = getHomeAppSlot(4);
                if (key != null && !key.isEmpty()) launchByComponentKey(key);
            } else {
                onLeftSoftkey();
            }
        });
        centerSoftkey.setOnClickListener(v -> {
            if (showingHome) {
                onLeftSoftkey();
            } else {
                onCenterSoftkey();
            }
        });
        rightSoftkey.setOnClickListener(v -> onRightSoftkey());

        showHome();
        WallpaperTheme.refreshAndApply(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        WallpaperTheme.refreshAndApply(this);
        if (showingHome) {
            refreshHome();
        } else {
            refreshMenu();
        }
        clockHandler.removeCallbacks(clockTick);
        clockHandler.post(clockTick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        clockHandler.removeCallbacks(clockTick);
    }

    @Override
    public void onBackPressed() {
        if (showingHome) {
            expandStatusBar();
            return;
        }
        showHome();
    }

    private void updateClock() {
        Date now = new Date();
        SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat dateFmt = new SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault());
        homeClock.setText(timeFmt.format(now));
        homeDate.setText(dateFmt.format(now));
    }

    private void showHome() {
        showingHome = true;
        homeContainer.setVisibility(View.VISIBLE);
        menuContainer.setVisibility(View.GONE);
        refreshHome();
        updateSoftkeys();
    }

    private void showMenu() {
        showingHome = false;
        homeContainer.setVisibility(View.GONE);
        menuContainer.setVisibility(View.VISIBLE);
        refreshMenu();
        updateSoftkeys();
    }

    private void refreshHome() {
        updateClock();
        updateSoftkeys();
    }

    private void updateDpadHint() {
        Map<String, AppEntry> apps = loadInstalledApps();
        List<String> slots = store.getHomeApps();
        String centerKey = slots.size() > 4 ? slots.get(4) : null;
        boolean hasCenterApp = showingHome && centerKey != null && !centerKey.isEmpty() && apps.containsKey(centerKey);
        if (hasCenterApp) {
            leftSoftkey.setText(apps.get(centerKey).label);
            leftSoftkey.setVisibility(View.VISIBLE);
        } else if (showingHome) {
            leftSoftkey.setText("");
        }
        if (leftSoftkeyIcon != null) {
            leftSoftkeyIcon.setImageDrawable(null);
            leftSoftkeyIcon.setVisibility(View.GONE);
        }
        if (centerSoftkeyIcon != null) {
            centerSoftkeyIcon.setImageDrawable(null);
            centerSoftkeyIcon.setVisibility(View.GONE);
        }
        centerSoftkey.setVisibility(View.VISIBLE);
    }

    private Map<String, String> loadInstalledAppNames() {
        Map<String, String> map = new HashMap<>();
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = getPackageManager().queryIntentActivities(intent, 0);
        for (ResolveInfo ri : infos) {
            if (ri.activityInfo == null) continue;
            ComponentName cn = new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name);
            CharSequence label = ri.loadLabel(getPackageManager());
            String name = label != null ? label.toString().trim() : "";
            if (name.isEmpty()) name = cn.getShortClassName();
            map.put(cn.flattenToString(), name);
        }
        return map;
    }

    private void onLeftSoftkey() {
        if (showingHome) {
            showMenu();
        } else {
            showOptionsMenu();
        }
    }

    private void onCenterSoftkey() {
        if (showingHome) {
            // no-op on home screen
        } else {
            openFocusedItem();
        }
    }

    private void onRightSoftkey() {
        if (showingHome) {
            startActivity(new Intent(this, LauncherSettingsActivity.class));
            return;
        }
        showHome();
    }

    private void refreshMenu() {
        List<AppEntry> entries = buildEntries();
        adapter.setItems(entries);
        updateTitle();
        updateSubtitle();
        updateSoftkeys();
        emptyText.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        grid.setVisibility(entries.isEmpty() ? View.GONE : View.VISIBLE);
        if (!entries.isEmpty()) {
            grid.post(() -> {
                View focused = getCurrentFocus();
                if (focused == null || !isDescendantOfRecycler(focused)) {
                    grid.scrollToPosition(0);
                    RecyclerView.ViewHolder vh = grid.findViewHolderForAdapterPosition(0);
                    if (vh != null) vh.itemView.requestFocus();
                    else {
                        grid.postDelayed(() -> {
                            RecyclerView.ViewHolder vh2 = grid.findViewHolderForAdapterPosition(0);
                            if (vh2 != null) vh2.itemView.requestFocus();
                        }, 100);
                    }
                }
            });
        }
    }

    private boolean isDescendantOfRecycler(View v) {
        View p = v;
        while (p != null) {
            if (p == grid) return true;
            if (p.getParent() instanceof View) p = (View) p.getParent();
            else break;
        }
        return false;
    }

    private void updateTitle() {
        if (showingHome) return;
        View topBar = findViewById(R.id.topBar);
        View divider = findViewById(R.id.menuDivider);
        titleText.setText("");
        titleText.setVisibility(View.GONE);
        if (topBar != null) topBar.setVisibility(View.GONE);
        if (divider != null) divider.setVisibility(View.GONE);
    }

    private void updateSubtitle() {
        if (showingHome) return;
        subtitleText.setVisibility(View.GONE);
    }

    private void updateSoftkeys() {
        if (showingHome) {
            leftSoftkey.setText("");
            centerSoftkey.setText(R.string.menu);
            rightSoftkey.setText(R.string.launcher_settings_short);
            updateDpadHint();
            return;
        }
        leftSoftkey.setText(R.string.options);
        centerSoftkey.setText(R.string.open);
        rightSoftkey.setText(R.string.back);
        updateDpadHint();
    }

    private List<AppEntry> buildEntries() {
        Map<String, AppEntry> appsByKey = loadInstalledApps();
        Set<String> hidden = store.getHidden();
        List<AppEntry> result = new ArrayList<>();
        for (AppEntry app : appsByKey.values()) {
            if (hidden.contains(app.key())) continue;
            result.add(app);
        }
        Collections.sort(result, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return result;
    }

    private Map<String, AppEntry> loadInstalledApps() {
        Map<String, AppEntry> map = new HashMap<>();
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = getPackageManager().queryIntentActivities(intent, 0);
        for (ResolveInfo ri : infos) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            String cls = ri.activityInfo.name;
            ComponentName cn = new ComponentName(pkg, cls);
            if (pkg.equals(getPackageName())) continue;
            CharSequence labelCs = ri.loadLabel(getPackageManager());
            String label = labelCs != null ? labelCs.toString().trim() : "";
            if (label.isEmpty()) {
                try {
                    CharSequence appLabel = getPackageManager().getApplicationLabel(
                            getPackageManager().getApplicationInfo(pkg, 0));
                    if (appLabel != null) label = appLabel.toString().trim();
                } catch (Exception ignored) {
                }
            }
            if (label.isEmpty()) {
                label = ri.activityInfo.name != null ? ri.activityInfo.name : pkg;
            }
            Drawable icon = ri.loadIcon(getPackageManager());
            AppEntry entry = AppEntry.app(label, cn, icon);
            map.put(entry.key(), entry);
        }
        return map;
    }

    @Override
    public void onItemClick(AppEntry entry, int position) {
        handleOpen(entry);
    }

    @Override
    public void onItemLongClick(AppEntry entry, int position) {
        openAppDetails(entry);
    }

    @Override
    public void onItemFocused(AppEntry entry, int position) {
    }

    private void openFocusedItem() {
        View focused = grid.getFocusedChild();
        if (focused == null) focused = getCurrentFocus();
        if (focused != null) {
            int pos = grid.getChildAdapterPosition(focused);
            if (pos == RecyclerView.NO_POSITION) {
                View v = focused;
                while (v != null && v.getParent() != grid) {
                    if (v.getParent() instanceof View) v = (View) v.getParent();
                    else { v = null; break; }
                }
                if (v != null) pos = grid.getChildAdapterPosition(v);
            }
            if (pos != RecyclerView.NO_POSITION) {
                AppEntry entry = adapter.getItem(pos);
                if (entry != null) {
                    handleOpen(entry);
                    return;
                }
            }
        }
        if (adapter.getItemCount() > 0) {
            AppEntry entry = adapter.getItem(0);
            if (entry != null) handleOpen(entry);
        }
    }

    private void handleOpen(AppEntry entry) {
        launchApp(entry);
    }

    private void launchApp(AppEntry entry) {
        if (entry == null || entry.component == null) return;
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(entry.component);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open " + entry.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void launchByComponentKey(String componentKey) {
        if (componentKey == null) return;
        ComponentName cn = ComponentName.unflattenFromString(componentKey);
        if (cn == null) return;
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(cn);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open shortcut", Toast.LENGTH_SHORT).show();
        }
    }

    private void openAppDetails(AppEntry entry) {
        if (entry == null || entry.component == null) return;
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + entry.component.getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open app info", Toast.LENGTH_SHORT).show();
        }
    }

    private void showOptionsMenu() {
        if (showingHome) {
            showMenu();
            return;
        }
        List<CharSequence> options = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();

        AppEntry focused = getFocusedEntry();

        if (focused != null && focused.type == AppEntry.Type.APP) {
            options.add(getString(R.string.hide_app));
            actions.add(() -> hideApp(focused));
        }

        options.add(getString(R.string.manage_hidden));
        actions.add(() -> startActivity(new Intent(this, HiddenAppsActivity.class)));

        lastDialogOpenMs = System.currentTimeMillis();
        AlertDialog dialog = new AlertDialog.Builder(new ContextThemeWrapper(this, R.style.Theme_PrimeLauncher))
                .setTitle(R.string.options)
                .setItems(options.toArray(new CharSequence[0]), null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getListView().setOnItemClickListener((parent, view, which, id) -> {
            if (System.currentTimeMillis() - lastDialogOpenMs < DIALOG_GUARD_MS) return;
            dialog.dismiss();
            grid.postDelayed(actions.get(which), 300);
        });
    }

    private AppEntry getFocusedEntry() {
        if (showingHome) return null;
        View focused = getCurrentFocus();
        if (focused == null) return null;
        View v = focused;
        while (v != null && v.getParent() != grid) {
            if (v.getParent() instanceof View) v = (View) v.getParent();
            else { v = null; break; }
        }
        if (v == null) return null;
        int pos = grid.getChildAdapterPosition(v);
        if (pos == RecyclerView.NO_POSITION) return null;
        return adapter.getItem(pos);
    }

    private void hideApp(AppEntry entry) {
        if (entry == null || entry.type != AppEntry.Type.APP) return;
        String k = entry.key();
        store.setHidden(k, true);
        int digit = store.findShortcutDigitForApp(k);
        if (digit != -1) store.setShortcut(digit, null);
        Toast.makeText(this, R.string.app_hidden, Toast.LENGTH_SHORT).show();
        refreshMenu();
    }



    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (showingHome) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (event.getRepeatCount() == 0) {
                    event.startTracking();
                }
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_SOFT_RIGHT) {
                onRightSoftkey();
                return true;
            }
            int slot = dpadSlotForKey(keyCode);
            if (slot >= 0) {
                String key = getHomeAppSlot(slot);
                if (key != null && !key.isEmpty()) {
                    launchByComponentKey(key);
                    return true;
                }
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
                if (event.getRepeatCount() == 0) {
                    event.startTracking();
                }
                return true;
            }
        }
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            if (showingHome) {
                String key = getHomeAppSlot(4);
                if (key != null && !key.isEmpty()) {
                    launchByComponentKey(key);
                }
                return true;
            }
            showOptionsMenu();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SOFT_LEFT) {
            if (showingHome) {
                String key = getHomeAppSlot(4);
                if (key != null && !key.isEmpty()) {
                    launchByComponentKey(key);
                }
                return true;
            }
            onLeftSoftkey();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            showHome();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SOFT_RIGHT) {
            onRightSoftkey();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private String getHomeAppSlot(int slot) {
        List<String> slots = store.getHomeApps();
        if (slot < 0 || slot >= slots.size()) return null;
        return slots.get(slot);
    }

    private int dpadSlotForKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT: return 0;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return 1;
            case KeyEvent.KEYCODE_DPAD_UP: return 2;
            default: return -1;
        }
    }

    @Override
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (showingHome && keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            expandQuickSettings();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            if (showingHome) {
                openRecentApps();
                return true;
            }
            return super.onKeyLongPress(keyCode, event);
        }


        return super.onKeyLongPress(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (showingHome && keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (!event.isCanceled()) {
                expandStatusBar();
            }
            return true;
        }
        if (showingHome && (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)) {
            if (!event.isCanceled()) {
                showMenu();
            }
            return true;
        }



        char dialChar = dialCharFromKeyCode(keyCode);
        if (showingHome && dialChar != 0) {
            openDialer(String.valueOf(dialChar));
            return true;
        }

        if (!showingHome) {
            int digit = digitFromKeyCode(keyCode);
            if (digit >= 1 && digit <= 9 && event.getEventTime() - event.getDownTime() < 600) {
                String target = store.getShortcut(digit);
                if (target != null && !target.isEmpty()) {
                    launchByComponentKey(target);
                    return true;
                }
            }
        }
        return super.onKeyUp(keyCode, event);
    }

    private int digitFromKeyCode(int keyCode) {
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return keyCode - KeyEvent.KEYCODE_0;
        }
        if (keyCode >= KeyEvent.KEYCODE_NUMPAD_0 && keyCode <= KeyEvent.KEYCODE_NUMPAD_9) {
            return keyCode - KeyEvent.KEYCODE_NUMPAD_0;
        }
        return -1;
    }

    private char dialCharFromKeyCode(int keyCode) {
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return (char) ('0' + (keyCode - KeyEvent.KEYCODE_0));
        }
        if (keyCode >= KeyEvent.KEYCODE_NUMPAD_0 && keyCode <= KeyEvent.KEYCODE_NUMPAD_9) {
            return (char) ('0' + (keyCode - KeyEvent.KEYCODE_NUMPAD_0));
        }
        if (keyCode == KeyEvent.KEYCODE_STAR) return '*';
        if (keyCode == KeyEvent.KEYCODE_POUND) return '#';
        return 0;
    }

    private void openDialer(String number) {
        try {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + Uri.encode(number)));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open dialer", Toast.LENGTH_SHORT).show();
        }
    }

    private void expandStatusBar() {
        try {
            @SuppressWarnings("WrongConstant")
            Object sbservice = getSystemService("statusbar");
            Class<?> statusBarManager = Class.forName("android.app.StatusBarManager");
            java.lang.reflect.Method expand;
            if (android.os.Build.VERSION.SDK_INT >= 17) {
                expand = statusBarManager.getMethod("expandNotificationsPanel");
            } else {
                expand = statusBarManager.getMethod("expand");
            }
            expand.setAccessible(true);
            expand.invoke(sbservice);
        } catch (Exception e) {
            try {
                @SuppressWarnings("WrongConstant")
                Object sbservice = getSystemService("statusbar");
                Class<?> statusBarManager = Class.forName("android.app.StatusBarManager");
                java.lang.reflect.Method expand = statusBarManager.getMethod("expand");
                expand.setAccessible(true);
                expand.invoke(sbservice);
            } catch (Exception ignored) {
                Toast.makeText(this, "Cannot open status bar", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void expandQuickSettings() {
        try {
            @SuppressWarnings("WrongConstant")
            Object sbservice = getSystemService("statusbar");
            Class<?> statusBarManager = Class.forName("android.app.StatusBarManager");
            java.lang.reflect.Method expand;
            if (android.os.Build.VERSION.SDK_INT >= 17) {
                expand = statusBarManager.getMethod("expandSettingsPanel");
            } else {
                expand = statusBarManager.getMethod("expand");
            }
            expand.setAccessible(true);
            expand.invoke(sbservice);
        } catch (Exception e) {
            expandStatusBar();
        }
    }

    private void openRecentApps() {
        try {
            @SuppressWarnings("WrongConstant")
            Object sbservice = getSystemService("statusbar");
            Class<?> statusBarManager = Class.forName("android.app.StatusBarManager");
            java.lang.reflect.Method toggleRecentApps = statusBarManager.getMethod("toggleRecentApps");
            toggleRecentApps.setAccessible(true);
            toggleRecentApps.invoke(sbservice);
            return;
        } catch (Throwable ignored) {
        }
        try {
            Class<?> serviceManager = Class.forName("android.os.ServiceManager");
            java.lang.reflect.Method getService = serviceManager.getMethod("getService", String.class);
            Object binder = getService.invoke(null, "statusbar");
            Class<?> stub = Class.forName("com.android.internal.statusbar.IStatusBarService$Stub");
            java.lang.reflect.Method asInterface = stub.getMethod("asInterface", android.os.IBinder.class);
            Object service = asInterface.invoke(null, binder);
            java.lang.reflect.Method toggleRecentApps = service.getClass().getMethod("toggleRecentApps");
            toggleRecentApps.invoke(service);
            return;
        } catch (Throwable ignored) {
        }
        try {
            Intent intent = new Intent();
            intent.setComponent(new android.content.ComponentName("com.android.systemui", "com.android.systemui.recent.RecentsActivity"));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable ignored) {
            Toast.makeText(this, "Cannot open recent apps", Toast.LENGTH_SHORT).show();
        }
    }
}
