package app.launcher.prime;

import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ClockSettingsActivity extends AppCompatActivity {

    private final List<String> items = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private LauncherStore store;
    private ThemedArrayAdapter adapter;
    private ListView listView;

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

        title.setText(R.string.clock_settings);
        hint.setText(R.string.clock_settings_hint);
        left.setText("");
        center.setText(R.string.open);
        right.setText(R.string.back);

        adapter = new ThemedArrayAdapter(this, R.layout.item_list_simple, R.id.listItemText, items);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> runAction(position));

        right.setOnClickListener(v -> finish());
        center.setOnClickListener(v -> {
            int pos = listView.getCheckedItemPosition();
            if (pos < 0) pos = listView.getSelectedItemPosition();
            if (pos < 0) pos = 0;
            runAction(pos);
        });

        rebuild();
    }

    @Override
    protected void onResume() {
        super.onResume();
        WallpaperTheme.refreshAndApply(this);
        rebuild();
    }

    private void rebuild() {
        items.clear();
        actions.clear();

        addItem(getString(R.string.show_clock) + ": " + onOff(store.isShowClock()),
                () -> { store.setShowClock(!store.isShowClock()); rebuild(); });
        addItem(getString(R.string.show_clock_date) + ": " + onOff(store.isShowClockDate()),
                () -> { store.setShowClockDate(!store.isShowClockDate()); rebuild(); });
        addItem(getString(R.string.date_format) + ": " + store.getDateFormat(),
                this::showDateFormatDialog);
        addItem(getString(R.string.show_battery) + ": " + onOff(store.isShowBattery()),
                () -> { store.setShowBattery(!store.isShowBattery()); rebuild(); });
        addItem(getString(R.string.show_ram) + ": " + onOff(store.isShowRam()),
                () -> { store.setShowRam(!store.isShowRam()); rebuild(); });
        addItem(getString(R.string.show_storage) + ": " + onOff(store.isShowStorage()),
                () -> { store.setShowStorage(!store.isShowStorage()); rebuild(); });
        addItem(getString(R.string.show_weather) + ": " + onOff(store.isShowWeather()),
                () -> { store.setShowWeather(!store.isShowWeather()); rebuild(); });
        addItem(getString(R.string.weather_city) + ": " + store.getWeatherCity(),
                () -> showWeatherCityDialog());
        addItem(getString(R.string.home_text_color) + ": " + colorModeLabel(store.getHomeTextColorMode()),
                this::showColorModeDialog);
        addItem(getString(R.string.clock_position) + ": " + clockPositionLabel(store.getClockPosition()),
                this::showClockPositionDialog);
        addItem(getString(R.string.clock_size) + ": " + clockSizeLabel(store.getClockSize()),
                this::showClockSizeDialog);
        addItem(getString(R.string.clock_format) + ": " + (store.isClock24h() ? getString(R.string.clock_format_24h) : getString(R.string.clock_format_12h)),
                this::showClockFormatDialog);

        adapter.notifyDataSetChanged();
    }

    private String onOff(boolean value) {
        return value ? getString(R.string.show) : getString(R.string.hide);
    }

    private String colorModeLabel(String mode) {
        if (LauncherStore.HOME_TEXT_COLOR_LIGHT.equals(mode)) return getString(R.string.color_light);
        if (LauncherStore.HOME_TEXT_COLOR_DARK.equals(mode)) return getString(R.string.color_dark);
        return getString(R.string.color_auto);
    }

    private void addItem(String label, Runnable action) {
        items.add(label);
        actions.add(action);
    }

    private void runAction(int position) {
        if (position < 0 || position >= actions.size()) return;
        actions.get(position).run();
    }

    private String clockPositionLabel(String pos) {
        if (LauncherStore.CLOCK_POS_MIDDLE.equals(pos)) return getString(R.string.clock_position_middle);
        if (LauncherStore.CLOCK_POS_BOTTOM.equals(pos)) return getString(R.string.clock_position_bottom);
        return getString(R.string.clock_position_top);
    }

    private String clockSizeLabel(String size) {
        if (LauncherStore.CLOCK_SIZE_SMALL.equals(size)) return getString(R.string.clock_size_small);
        if (LauncherStore.CLOCK_SIZE_LARGE.equals(size)) return getString(R.string.clock_size_large);
        return getString(R.string.clock_size_normal);
    }

    private void showDateFormatDialog() {
        final String[] presets = new String[] {
                LauncherStore.DEFAULT_DATE_FORMAT,
                "dd MMM yyyy",
                "EEE, MMM dd",
                "MM/dd/yyyy",
                "dd/MM/yyyy",
                "yyyy-MM-dd"
        };
        Date now = new Date();
        List<CharSequence> labels = new ArrayList<>();
        for (String p : presets) {
            labels.add(formatPreview(p, now));
        }
        labels.add(getString(R.string.date_format_custom));

        new AlertDialog.Builder(this)
                .setTitle(R.string.date_format)
                .setItems(labels.toArray(new CharSequence[0]), (dialog, which) -> {
                    if (which >= 0 && which < presets.length) {
                        store.setDateFormat(presets[which]);
                        rebuild();
                    } else {
                        showCustomDateFormatDialog();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showCustomDateFormatDialog() {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(store.getDateFormat());
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle(R.string.date_format_custom)
                .setMessage(R.string.date_format_custom_hint)
                .setView(input)
                .setPositiveButton(R.string.ok, (d, w) -> {
                    String value = input.getText() != null ? input.getText().toString().trim() : "";
                    if (value.isEmpty()) return;
                    try {
                        new SimpleDateFormat(value, Locale.getDefault()).format(new Date());
                        store.setDateFormat(value);
                        rebuild();
                    } catch (Exception ignored) {
                        // ignore invalid format
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String formatPreview(String pattern, Date now) {
        try {
            return new SimpleDateFormat(pattern, Locale.getDefault()).format(now) + "  (" + pattern + ")";
        } catch (Exception e) {
            return pattern;
        }
    }

    private void showColorModeDialog() {
        final String[] values = {
                LauncherStore.HOME_TEXT_COLOR_AUTO,
                LauncherStore.HOME_TEXT_COLOR_LIGHT,
                LauncherStore.HOME_TEXT_COLOR_DARK
        };
        final CharSequence[] labels = {
                getString(R.string.color_auto),
                getString(R.string.color_light),
                getString(R.string.color_dark)
        };
        int checked = indexOf(values, store.getHomeTextColorMode(), 0);
        new AlertDialog.Builder(this)
                .setTitle(R.string.home_text_color)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    store.setHomeTextColorMode(values[which]);
                    dialog.dismiss();
                    rebuild();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showWeatherCityDialog() {
        final EditText input = new EditText(this);
        input.setText(store.getWeatherCity());
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle(R.string.weather_city)
                .setMessage(R.string.weather_city_hint)
                .setView(input)
                .setPositiveButton(R.string.ok, (d, w) -> {
                    String value = input.getText() != null ? input.getText().toString().trim() : "";
                    if (!value.isEmpty()) {
                        store.setWeatherCity(value);
                        rebuild();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showClockPositionDialog() {
        final String[] values = {
                LauncherStore.CLOCK_POS_TOP,
                LauncherStore.CLOCK_POS_MIDDLE,
                LauncherStore.CLOCK_POS_BOTTOM
        };
        final CharSequence[] labels = {
                getString(R.string.clock_position_top),
                getString(R.string.clock_position_middle),
                getString(R.string.clock_position_bottom)
        };
        int checked = indexOf(values, store.getClockPosition(), 0);
        new AlertDialog.Builder(this)
                .setTitle(R.string.clock_position)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    store.setClockPosition(values[which]);
                    dialog.dismiss();
                    rebuild();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showClockSizeDialog() {
        final String[] values = {
                LauncherStore.CLOCK_SIZE_SMALL,
                LauncherStore.CLOCK_SIZE_NORMAL,
                LauncherStore.CLOCK_SIZE_LARGE
        };
        final CharSequence[] labels = {
                getString(R.string.clock_size_small),
                getString(R.string.clock_size_normal),
                getString(R.string.clock_size_large)
        };
        int checked = indexOf(values, store.getClockSize(), 1);
        new AlertDialog.Builder(this)
                .setTitle(R.string.clock_size)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    store.setClockSize(values[which]);
                    dialog.dismiss();
                    rebuild();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showClockFormatDialog() {
        final CharSequence[] labels = {
                getString(R.string.clock_format_24h),
                getString(R.string.clock_format_12h)
        };
        int checked = store.isClock24h() ? 0 : 1;
        new AlertDialog.Builder(this)
                .setTitle(R.string.clock_format)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    store.setClock24h(which == 0);
                    dialog.dismiss();
                    rebuild();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private int indexOf(String[] values, String current, int fallback) {
        if (current == null) return fallback;
        for (int i = 0; i < values.length; i++) {
            if (current.equals(values[i])) return i;
        }
        return fallback;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_SOFT_RIGHT || keyCode == KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
