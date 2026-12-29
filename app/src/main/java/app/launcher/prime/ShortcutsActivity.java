package app.launcher.prime;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.ArrayAdapter;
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

    private LauncherStore store;
    private final List<String> rows = new ArrayList<>();
    private ArrayAdapter<String> adapter;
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

        adapter = new ArrayAdapter<>(this, R.layout.item_list_simple, R.id.listItemText, rows);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> editSlot(position + 1));

        right.setOnClickListener(v -> finish());
        center.setOnClickListener(v -> {
            int pos = listView.getCheckedItemPosition();
            if (pos < 0) pos = listView.getSelectedItemPosition();
            if (pos < 0) pos = 0;
            editSlot(pos + 1);
        });

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        appNames = loadAppNames();
        rows.clear();
        for (int d = 1; d <= 9; d++) {
            String key = store.getShortcut(d);
            String name = getString(R.string.not_assigned);
            if (key != null) {
                name = (appNames.containsKey(key) ? appNames.get(key) : key);
            }
            rows.add(getString(R.string.shortcut_slot_format, d, name));
        }
        adapter.notifyDataSetChanged();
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

    private void editSlot(int digit) {
        if (digit < 1 || digit > 9) return;
        if (System.currentTimeMillis() - lastDialogOpenMs < 400) return;
        final List<String> keys = new ArrayList<>(appNames.keySet());
        Collections.sort(keys, (a, b) -> ((String)appNames.get(a)).compareToIgnoreCase((String)appNames.get(b)));

        List<CharSequence> items = new ArrayList<>();
        items.add(getString(R.string.clear_shortcut));
        for (String k : keys) items.add(appNames.get(k));

        lastDialogOpenMs = System.currentTimeMillis();
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Key " + digit)
                .setItems(items.toArray(new CharSequence[0]), null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getListView().setOnItemClickListener((parent, view, which, id) -> {
            if (System.currentTimeMillis() - lastDialogOpenMs < 700) return;
            lastDialogOpenMs = System.currentTimeMillis();
            dialog.dismiss();
            if (which == 0) {
                store.setShortcut(digit, null);
                Toast.makeText(this, R.string.shortcut_cleared, Toast.LENGTH_SHORT).show();
            } else {
                String selectedKey = keys.get(which - 1);
                store.setShortcut(digit, selectedKey);
                Toast.makeText(this, R.string.shortcut_assigned, Toast.LENGTH_SHORT).show();
            }
            load();
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_SOFT_RIGHT || keyCode == KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        // Allow pressing number key to jump to that slot
        if (keyCode >= KeyEvent.KEYCODE_1 && keyCode <= KeyEvent.KEYCODE_9) {
            int digit = keyCode - KeyEvent.KEYCODE_0;
            editSlot(digit);
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
