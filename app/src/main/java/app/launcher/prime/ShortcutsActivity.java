package app.launcher.prime;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShortcutsActivity extends AppCompatActivity {

    private static final int TYPE_HOME = 0;
    private static final int TYPE_DIGIT = 1;

    private static class Row {
        final int type;
        final int index; // home slot or digit
        final String label;

        Row(int type, int index, String label) {
            this.type = type;
            this.index = index;
            this.label = label;
        }
    }

    private LauncherStore store;
    private final List<Row> rowData = new ArrayList<>();
    private final List<String> rows = new ArrayList<>();
    private ThemedArrayAdapter adapter;
    private ListView listView;
    private Map<String, String> appNames;
    private long lastDialogOpenMs = 0;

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
        listView = findViewById(R.id.listView);

        title.setText(R.string.shortcuts);
        hint.setText(R.string.shortcuts_hint);
        left.setText("");
        center.setText(R.string.open);
        right.setText(R.string.back);

        adapter = new ThemedArrayAdapter(this, R.layout.item_list_simple, R.id.listItemText, rows);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> editRow(position));

        right.setOnClickListener(v -> finish());
        center.setOnClickListener(v -> {
            int pos = listView.getCheckedItemPosition();
            if (pos < 0) pos = listView.getSelectedItemPosition();
            if (pos < 0) pos = 0;
            editRow(pos);
        });

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        WallpaperTheme.refreshAndApply(this);
        load();
    }

    private void load() {
        appNames = loadAppNames();
        rowData.clear();
        rows.clear();

        addHomeRow(0, "DPAD Left");
        addHomeRow(1, "DPAD Right");
        addHomeRow(2, "DPAD Up");
        addHomeRow(4, "Left softkey");
        // Center DPAD: short=open menu, long=recent apps. DPAD Down: short=status bar, long=quick settings. Right softkey: short=settings, long=recent apps.

        for (int d = 1; d <= 9; d++) {
            String key = store.getShortcut(d);
            String name = getString(R.string.not_assigned);
            if (key != null) {
                name = appNames.containsKey(key) ? appNames.get(key) : key;
            }
            rowData.add(new Row(TYPE_DIGIT, d, "Key " + d));
            rows.add("Key " + d + ": " + name);
        }

        adapter.notifyDataSetChanged();
    }

    private void addHomeRow(int slot, String label) {
        List<String> slots = store.getHomeApps();
        String key = (slot >= 0 && slot < slots.size()) ? slots.get(slot) : "";
        String name = getString(R.string.not_assigned);
        if (key != null && !key.isEmpty()) {
            name = appNames.containsKey(key) ? appNames.get(key) : key;
        }
        rowData.add(new Row(TYPE_HOME, slot, label));
        rows.add(label + ": " + name);
    }

    private Map<String, String> loadAppNames() {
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

    private void editRow(int position) {
        if (position < 0 || position >= rowData.size()) return;
        if (System.currentTimeMillis() - lastDialogOpenMs < 400) return;
        final Row row = rowData.get(position);

        final List<String> keys = new ArrayList<>(appNames.keySet());
        Collections.sort(keys, (a, b) -> appNames.get(a).compareToIgnoreCase(appNames.get(b)));

        List<CharSequence> items = new ArrayList<>();
        items.add(getString(R.string.clear_shortcut));
        for (String k : keys) items.add(appNames.get(k));

        lastDialogOpenMs = System.currentTimeMillis();
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(row.label)
                .setItems(items.toArray(new CharSequence[0]), null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getListView().setOnItemClickListener((parent, view, which, id) -> {
            if (System.currentTimeMillis() - lastDialogOpenMs < 700) return;
            lastDialogOpenMs = System.currentTimeMillis();
            dialog.dismiss();
            String selectedKey = null;
            if (which > 0) {
                selectedKey = keys.get(which - 1);
            }

            if (row.type == TYPE_HOME) {
                store.setHomeApp(row.index, selectedKey);
            } else {
                store.setShortcut(row.index, selectedKey);
            }
            Toast.makeText(this, which == 0 ? R.string.shortcut_cleared : R.string.shortcut_assigned, Toast.LENGTH_SHORT).show();
            load();
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_SOFT_RIGHT || keyCode == KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        // Allow pressing number key to jump to that slot row
        if (keyCode >= KeyEvent.KEYCODE_1 && keyCode <= KeyEvent.KEYCODE_9) {
            int digit = keyCode - KeyEvent.KEYCODE_0;
            for (int i = 0; i < rowData.size(); i++) {
                Row row = rowData.get(i);
                if (row.type == TYPE_DIGIT && row.index == digit) {
                    editRow(i);
                    return true;
                }
            }
        }
        return super.onKeyDown(keyCode, event);
    }
}
