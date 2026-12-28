package app.launcher.prime;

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
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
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

public class MainActivity extends AppCompatActivity implements AppGridAdapter.Listener {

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
    private RecyclerView homeAppsGrid;
    private TextView homeAppsEmpty;
    private AppGridAdapter homeAppAdapter;

    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            clockHandler.postDelayed(this, 30_000);
        }
    };

    private boolean showingHome = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
        homeAppsGrid = findViewById(R.id.homeAppsGrid);
        homeAppsEmpty = findViewById(R.id.homeAppsEmpty);

        homeAppAdapter = new AppGridAdapter(new AppGridAdapter.Listener() {
            @Override
            public void onItemClick(AppEntry entry, int position) {
                launchApp(entry);
            }

            @Override
            public void onItemLongClick(AppEntry entry, int position) {
                showHomeQuickAppsEditor();
            }

            @Override
            public void onItemFocused(AppEntry entry, int position) {
            }
        });
        homeAppsGrid.setLayoutManager(new GridLayoutManager(this, 1, GridLayoutManager.HORIZONTAL, false));
        homeAppsGrid.setAdapter(homeAppAdapter);
        homeAppsGrid.setItemAnimator(null);
        float density = getResources().getDisplayMetrics().density;
        homeAppAdapter.setFixedItemWidthPx((int) (72 * density));
        homeAppAdapter.setIconSizePx((int) (40 * density));

        adapter = new AppGridAdapter(this);
        grid.setLayoutManager(new GridLayoutManager(this, 3));
        grid.setAdapter(adapter);
        grid.setItemAnimator(null);

        leftSoftkey.setOnClickListener(v -> onLeftSoftkey());
        centerSoftkey.setOnClickListener(v -> onCenterSoftkey());
        rightSoftkey.setOnClickListener(v -> onRightSoftkey());

        showHome();
    }

    @Override
    protected void onResume() {
        super.onResume();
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
        loadHomeQuickApps();
        updateSoftkeys();
    }

    private void loadHomeQuickApps() {
        Map<String, AppEntry> apps = loadInstalledApps();
        List<String> slots = store.getHomeApps();
        List<AppEntry> entries = new ArrayList<>();
        for (String key : slots) {
            if (key != null && !key.isEmpty() && apps.containsKey(key)) {
                entries.add(apps.get(key));
            }
        }
        homeAppAdapter.setItems(entries);
        boolean has = !entries.isEmpty();
        homeAppsGrid.setVisibility(has ? View.VISIBLE : View.GONE);
        homeAppsEmpty.setVisibility(has ? View.GONE : View.VISIBLE);
        if (has) {
            homeAppsGrid.post(() -> {
                RecyclerView.ViewHolder vh = homeAppsGrid.findViewHolderForAdapterPosition(0);
                if (vh != null) vh.itemView.requestFocus();
                else {
                    homeAppsGrid.postDelayed(() -> {
                        RecyclerView.ViewHolder vh2 = homeAppsGrid.findViewHolderForAdapterPosition(0);
                        if (vh2 != null) vh2.itemView.requestFocus();
                    }, 100);
                }
            });
        }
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
            openSelectedHomeApp();
        } else {
            openFocusedItem();
        }
    }

    private void openSelectedHomeApp() {
        if (homeAppAdapter == null || homeAppAdapter.getItemCount() == 0) return;
        View focused = homeAppsGrid.getFocusedChild();
        if (focused == null) focused = getCurrentFocus();
        if (focused != null) {
            int pos = homeAppsGrid.getChildAdapterPosition(focused);
            if (pos == RecyclerView.NO_POSITION) {
                View v = focused;
                while (v != null && v.getParent() != homeAppsGrid) {
                    if (v.getParent() instanceof View) v = (View) v.getParent();
                    else { v = null; break; }
                }
                if (v != null) pos = homeAppsGrid.getChildAdapterPosition(v);
            }
            if (pos != RecyclerView.NO_POSITION) {
                AppEntry entry = homeAppAdapter.getItem(pos);
                if (entry != null) {
                    launchApp(entry);
                    return;
                }
            }
        }
        AppEntry first = homeAppAdapter.getItem(0);
        if (first != null) launchApp(first);
    }

    private void onRightSoftkey() {
        if (showingHome) {
            expandStatusBar();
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
            leftSoftkey.setText(R.string.menu);
            centerSoftkey.setText(homeAppAdapter != null && homeAppAdapter.getItemCount() > 0 ? getString(R.string.open) : "");
            rightSoftkey.setText(R.string.status);
            return;
        }
        leftSoftkey.setText(R.string.options);
        centerSoftkey.setText(R.string.open);
        rightSoftkey.setText(R.string.back);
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

            options.add(getString(R.string.uninstall_app));
            actions.add(() -> uninstallApp(focused));
        }

        options.add(getString(R.string.manage_hidden));
        actions.add(() -> startActivity(new Intent(this, HiddenAppsActivity.class)));

        options.add(getString(R.string.home_quick_apps));
        actions.add(this::showHomeQuickAppsEditor);

        options.add(getString(R.string.shortcuts));
        actions.add(() -> startActivity(new Intent(this, ShortcutsActivity.class)));

        options.add(getString(R.string.set_wallpaper));
        actions.add(this::setWallpaperAction);

        new AlertDialog.Builder(this)
                .setTitle(R.string.options)
                .setItems(options.toArray(new CharSequence[0]), (d, which) -> actions.get(which).run())
                .setNegativeButton(R.string.cancel, null)
                .show();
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

    private void uninstallApp(AppEntry entry) {
        if (entry == null || entry.type != AppEntry.Type.APP || entry.component == null) return;
        try {
            Intent intent = new Intent(Intent.ACTION_DELETE);
            intent.setData(Uri.parse("package:" + entry.component.getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot uninstall " + entry.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void showHomeQuickAppsEditor() {
        final List<String> slots = store.getHomeApps();
        final Map<String, String> names = loadInstalledAppNames();
        CharSequence[] items = new CharSequence[4];
        for (int i = 0; i < 4; i++) {
            String k = slots.get(i);
            String name = (k != null && !k.isEmpty() && names.containsKey(k)) ? names.get(k) : getString(R.string.not_assigned);
            items[i] = "Slot " + (i + 1) + ": " + name;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.home_quick_apps)
                .setItems(items, (d, which) -> pickHomeQuickApp(which))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void pickHomeQuickApp(final int slot) {
        final Map<String, String> names = loadInstalledAppNames();
        final List<String> keys = new ArrayList<>(names.keySet());
        Collections.sort(keys, (a, b) -> {
            String na = names.containsKey(a) ? names.get(a) : a;
            String nb = names.containsKey(b) ? names.get(b) : b;
            return na.compareToIgnoreCase(nb);
        });
        List<CharSequence> items = new ArrayList<>();
        items.add(getString(R.string.clear_shortcut));
        for (String k : keys) {
            String name = names.containsKey(k) ? names.get(k) : k;
            items.add(name);
        }
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.select_app))
                .setItems(items.toArray(new CharSequence[0]), (d, which) -> {
                    if (which == 0) {
                        store.setHomeApp(slot, null);
                    } else {
                        store.setHomeApp(slot, keys.get(which - 1));
                    }
                    refreshHome();
                    showHomeQuickAppsEditor();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void setWallpaperAction() {
        try {
            Intent intent = new Intent(Intent.ACTION_SET_WALLPAPER);
            startActivity(Intent.createChooser(intent, getString(R.string.set_wallpaper)));
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open wallpaper settings", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            if (showingHome) showMenu();
            else showOptionsMenu();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SOFT_LEFT) {
            onLeftSoftkey();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SOFT_RIGHT) {
            onRightSoftkey();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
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
}
