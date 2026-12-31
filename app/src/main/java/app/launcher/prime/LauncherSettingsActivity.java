package app.launcher.prime;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class LauncherSettingsActivity extends AppCompatActivity {

    private final List<String> items = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private LauncherStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);

        store = new LauncherStore(this);

        TextView title = findViewById(R.id.listTitle);
        TextView hint = findViewById(R.id.listHint);
        TextView left = findViewById(R.id.listLeftSoftkey);
        TextView center = findViewById(R.id.listCenterSoftkey);
        TextView right = findViewById(R.id.listRightSoftkey);
        ListView listView = findViewById(R.id.listView);

        title.setText(R.string.launcher_settings);
        hint.setText(R.string.launcher_settings_hint);
        left.setText(R.string.system_settings_short);
        center.setText(R.string.open);
        right.setText(R.string.back);

        addItem(getString(R.string.set_wallpaper), this::openWallpaperPicker);
        addItem(getString(R.string.clock_settings), () -> startActivity(new Intent(this, ClockSettingsActivity.class)));
        addItem(getString(R.string.shortcuts), () -> startActivity(new Intent(this, ShortcutsActivity.class)));
        addItem(getString(R.string.manage_hidden), () -> startActivity(new Intent(this, HiddenAppsActivity.class)));
        addItem(getString(R.string.backup_settings), this::backupSettings);
        addItem(getString(R.string.restore_settings), this::restoreSettings);
        addItem(getString(R.string.about), this::showAbout);

        ThemedArrayAdapter adapter = new ThemedArrayAdapter(this, R.layout.item_list_simple, R.id.listItemText, items);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> runAction(position));

        right.setOnClickListener(v -> finish());
        left.setOnClickListener(v -> openSystemSettings());
        center.setOnClickListener(v -> {
            int pos = listView.getCheckedItemPosition();
            if (pos < 0) pos = listView.getSelectedItemPosition();
            if (pos < 0) pos = 0;
            runAction(pos);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        WallpaperTheme.refreshAndApply(this);
    }

    private void openWallpaperPicker() {
        startActivity(new Intent(this, WallpaperPickerActivity.class));
    }


    private void addItem(String label, Runnable action) {
        items.add(label);
        actions.add(action);
    }

    private void runAction(int position) {
        if (position < 0 || position >= actions.size()) return;
        actions.get(position).run();
    }

    @Override
    public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
        if (keyCode == android.view.KeyEvent.KEYCODE_SOFT_LEFT || keyCode == android.view.KeyEvent.KEYCODE_MENU) {
            openSystemSettings();
            return true;
        }
        if (keyCode == android.view.KeyEvent.KEYCODE_SOFT_RIGHT || keyCode == android.view.KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void openSystemSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(this, R.string.cannot_open_settings, Toast.LENGTH_SHORT).show();
        }
    }

    private File backupFile() {
        // Use a public shared location so backups survive app uninstall.
        File base = android.os.Environment.getExternalStorageDirectory();
        if (base == null) base = getExternalFilesDir(null);
        if (base == null) base = getFilesDir();
        File dir = new File(base, "PrimeLauncher");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "launcher-settings.json");
    }

    private File legacyBackupFile() {
        File dir = getExternalFilesDir(null);
        if (dir == null) dir = getFilesDir();
        return new File(dir, "launcher-settings.json");
    }

    private void backupSettings() {
        try {
            File file = backupFile();
            JSONObject json = store.exportSettings();
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(json.toString(2).getBytes(StandardCharsets.UTF_8));
            }
            Toast.makeText(this, getString(R.string.backup_saved, file.getAbsolutePath()), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.backup_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void restoreSettings() {
        File file = backupFile();
        if (!file.exists()) {
            File legacy = legacyBackupFile();
            if (legacy.exists()) {
                file = legacy;
            }
        }
        if (!file.exists()) {
            Toast.makeText(this, getString(R.string.backup_not_found, file.getAbsolutePath()), Toast.LENGTH_LONG).show();
            return;
        }
        final File selected = file;
        new AlertDialog.Builder(this)
                .setTitle(R.string.restore_settings)
                .setMessage(getString(R.string.restore_confirm, selected.getAbsolutePath()))
                .setPositiveButton(R.string.ok, (d, w) -> doRestore(selected))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void doRestore(File file) {
        try {
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }
            store.importSettings(new JSONObject(sb.toString()));
            Toast.makeText(this, R.string.restore_done, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.restore_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void showAbout() {
        String version = "unknown";
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            version = pi.versionName + " (" + pi.versionCode + ")";
        } catch (Exception ignored) {
        }
        String message = "Version: " + version
                + "\nPackage: " + getPackageName()
                + "\nMin SDK: 19  •  Target SDK: 35"
                + "\nLicense: MIT"
                + "\nProject: https://github.com/tmdrkl/launcher.app";
        new AlertDialog.Builder(this)
                .setTitle(R.string.about)
                .setMessage(message)
                .setPositiveButton(R.string.ok, null)
                .setNeutralButton("GitHub", (d, w) -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/tmdrkl/launcher.app")));
                    } catch (Exception ignored) {
                    }
                })
                .show();
    }
}
