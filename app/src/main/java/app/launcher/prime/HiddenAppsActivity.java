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
import java.util.Set;

public class HiddenAppsActivity extends AppCompatActivity {

    private LauncherStore store;
    private final List<String> hiddenKeys = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private ThemedArrayAdapter adapter;
    private ListView listView;
    private TextView emptyText;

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
        emptyText = findViewById(R.id.emptyListText);

        title.setText(R.string.hidden_apps);
        hint.setText(R.string.hidden_apps_hint);
        left.setText(R.string.open);
        center.setText(R.string.unhide_app);
        right.setText(R.string.back);

        adapter = new ThemedArrayAdapter(this, R.layout.item_list_simple, R.id.listItemText, labels);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> unhide(position));
        listView.setEmptyView(emptyText);
        emptyText.setText(R.string.all_apps_visible);

        right.setOnClickListener(v -> finish());
        left.setOnClickListener(v -> {
            int pos = getSelectedPosition();
            if (pos >= 0) openSelected(pos);
        });
        center.setOnClickListener(v -> {
            int pos = getSelectedPosition();
            if (pos >= 0) unhide(pos);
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
        hiddenKeys.clear();
        labels.clear();
        Set<String> hidden = store.getHidden();
        Map<String, String> names = resolveNames(hidden);
        List<String> keys = new ArrayList<>(hidden);
        Collections.sort(keys, (a, b) -> {
            String na = (names.containsKey(a) ? names.get(a) : a);
            String nb = (names.containsKey(b) ? names.get(b) : b);
            return na.compareToIgnoreCase(nb);
        });
        for (String k : keys) {
            hiddenKeys.add(k);
            labels.add((names.containsKey(k) ? names.get(k) : k));
        }
        adapter.notifyDataSetChanged();
        if (!hiddenKeys.isEmpty()) {
            listView.requestFocus();
            listView.setSelection(0);
        }
    }

    private Map<String, String> resolveNames(Set<String> keys) {
        Map<String, String> out = new HashMap<>();
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos = getPackageManager().queryIntentActivities(intent, 0);
        for (ResolveInfo ri : infos) {
            if (ri.activityInfo == null) continue;
            ComponentName cn = new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name);
            String k = cn.flattenToString();
            if (keys.contains(k)) {
                CharSequence l = ri.loadLabel(getPackageManager());
                String name = l != null ? l.toString().trim() : "";
                if (name.isEmpty()) name = cn.getShortClassName();
                out.put(k, name);
            }
        }
        // fallback for apps no longer installed
        for (String k : keys) {
            if (!out.containsKey(k)) {
                ComponentName cn = ComponentName.unflattenFromString(k);
                out.put(k, cn != null ? cn.getPackageName() : k);
            }
        }
        return out;
    }

    private int getSelectedPosition() {
        int pos = listView.getCheckedItemPosition();
        if (pos < 0) pos = listView.getSelectedItemPosition();
        if (pos < 0 && !hiddenKeys.isEmpty()) pos = 0;
        return pos;
    }

    private void openSelected(int position) {
        if (position < 0 || position >= hiddenKeys.size()) return;
        openApp(hiddenKeys.get(position));
    }

    private void openApp(String componentKey) {
        ComponentName cn = ComponentName.unflattenFromString(componentKey);
        if (cn == null) {
            Toast.makeText(this, "Cannot open app", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(cn);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open app", Toast.LENGTH_SHORT).show();
        }
    }

    private void unhide(int position) {
        if (position < 0 || position >= hiddenKeys.size()) return;
        String k = hiddenKeys.get(position);
        store.unhide(k);
        Toast.makeText(this, "App unhidden", Toast.LENGTH_SHORT).show();
        load();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_SOFT_RIGHT || keyCode == KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SOFT_LEFT || keyCode == KeyEvent.KEYCODE_MENU) {
            int pos = getSelectedPosition();
            if (pos >= 0) openSelected(pos);
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
