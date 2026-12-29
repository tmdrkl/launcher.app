package app.launcher.prime;

import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class WallpaperPickerActivity extends AppCompatActivity {

    private static final class ImageItem {
        long id;
        String path;
        Uri uri;
        String bucketId;
        String bucketName;
    }

    private static final class FolderItem {
        String id;
        String name;
    }

    private final List<ImageItem> allImages = new ArrayList<>();
    private final List<ImageItem> images = new ArrayList<>();
    private final List<FolderItem> folders = new ArrayList<>();
    private ImageAdapter adapter;
    private GridView grid;
    private TextView emptyText;
    private LauncherStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wallpaper_picker);

        store = new LauncherStore(this);
        grid = findViewById(R.id.wallpaperGrid);
        emptyText = findViewById(R.id.wallpaperEmpty);
        TextView left = findViewById(R.id.wallpaperLeftSoftkey);
        TextView center = findViewById(R.id.wallpaperCenterSoftkey);
        TextView right = findViewById(R.id.wallpaperRightSoftkey);

        left.setText(R.string.wallpaper_folders);
        center.setText(R.string.open);
        right.setText(R.string.back);

        adapter = new ImageAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> setWallpaperFromItem(position));

        left.setOnClickListener(v -> showFoldersDialog());
        center.setOnClickListener(v -> {
            int pos = grid.getCheckedItemPosition();
            if (pos < 0) pos = grid.getSelectedItemPosition();
            if (pos < 0) pos = 0;
            setWallpaperFromItem(pos);
        });
        right.setOnClickListener(v -> finish());

        loadImages();
    }

    @Override
    protected void onResume() {
        super.onResume();
        WallpaperTheme.refreshAndApply(this);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_SOFT_LEFT || keyCode == KeyEvent.KEYCODE_MENU) {
            showFoldersDialog();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SOFT_RIGHT || keyCode == KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void showFoldersDialog() {
        if (folders.isEmpty()) {
            Toast.makeText(this, R.string.no_images, Toast.LENGTH_SHORT).show();
            return;
        }
        final String[] names = new String[folders.size()];
        final boolean[] checked = new boolean[folders.size()];
        final Set<String> hidden = store.getHiddenWallpaperFolders();
        for (int i = 0; i < folders.size(); i++) {
            FolderItem f = folders.get(i);
            names[i] = f.name;
            checked[i] = !hidden.contains(f.id);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.wallpaper_folders)
                .setMultiChoiceItems(names, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    Set<String> newHidden = store.getHiddenWallpaperFolders();
                    // rebuild from current choices
                    newHidden.clear();
                    for (int i = 0; i < folders.size(); i++) {
                        if (!checked[i]) newHidden.add(folders.get(i).id);
                    }
                    store.setHiddenWallpaperFolders(newHidden);
                    applyFolderFilter();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void loadImages() {
        new AsyncTask<Void, Void, List<ImageItem>>() {
            @Override
            protected List<ImageItem> doInBackground(Void... voids) {
                List<ImageItem> result = new ArrayList<>();
                String[] projection = new String[] {
                        MediaStore.Images.Media._ID,
                        MediaStore.Images.Media.DATA,
                        MediaStore.Images.Media.BUCKET_ID,
                        MediaStore.Images.Media.BUCKET_DISPLAY_NAME
                };
                Cursor cursor = null;
                try {
                    cursor = getContentResolver().query(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            projection,
                            null,
                            null,
                            MediaStore.Images.Media.DATE_MODIFIED + " DESC");
                    if (cursor != null) {
                        int idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                        int dataCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
                        int bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID);
                        int bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME);
                        while (cursor.moveToNext()) {
                            ImageItem item = new ImageItem();
                            item.id = cursor.getLong(idCol);
                            item.path = cursor.getString(dataCol);
                            item.bucketId = String.valueOf(cursor.getLong(bucketIdCol));
                            item.bucketName = cursor.getString(bucketNameCol);
                            if (item.bucketName == null || item.bucketName.trim().isEmpty()) {
                                item.bucketName = "Folder";
                            }
                            item.uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, String.valueOf(item.id));
                            result.add(item);
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (cursor != null) cursor.close();
                }
                return result;
            }

            @Override
            protected void onPostExecute(List<ImageItem> result) {
                allImages.clear();
                allImages.addAll(result);
                rebuildFolders();
                applyFolderFilter();
                if (!images.isEmpty()) {
                    grid.requestFocus();
                }
            }
        }.execute();
    }

    private void rebuildFolders() {
        Map<String, String> map = new LinkedHashMap<>();
        for (ImageItem item : allImages) {
            if (item.bucketId == null) continue;
            if (!map.containsKey(item.bucketId)) {
                map.put(item.bucketId, item.bucketName);
            }
        }
        folders.clear();
        for (Map.Entry<String, String> e : map.entrySet()) {
            FolderItem f = new FolderItem();
            f.id = e.getKey();
            f.name = e.getValue();
            folders.add(f);
        }
    }

    private void applyFolderFilter() {
        Set<String> hidden = store.getHiddenWallpaperFolders();
        images.clear();
        for (ImageItem item : allImages) {
            if (item.bucketId != null && hidden.contains(item.bucketId)) continue;
            images.add(item);
        }
        adapter.notifyDataSetChanged();
        emptyText.setVisibility(images.isEmpty() ? View.VISIBLE : View.GONE);
        grid.setVisibility(images.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void setWallpaperFromItem(int position) {
        if (position < 0 || position >= images.size()) return;
        final ImageItem item = images.get(position);
        new AsyncTask<Void, Void, Boolean>() {
            @Override
            protected Boolean doInBackground(Void... voids) {
                return saveWallpaper(item);
            }

            @Override
            protected void onPostExecute(Boolean ok) {
                if (Boolean.TRUE.equals(ok)) {
                    store.setWallpaperMode(LauncherStore.WALLPAPER_MODE_CROP);
                    WallpaperTheme.refreshAndApply(WallpaperPickerActivity.this);
                    Toast.makeText(WallpaperPickerActivity.this, R.string.wallpaper_set, Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(WallpaperPickerActivity.this, R.string.wallpaper_set_failed, Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }

    private boolean saveWallpaper(ImageItem item) {
        InputStream in = null;
        FileOutputStream out = null;
        try {
            ContentResolver cr = getContentResolver();
            in = cr.openInputStream(item.uri);
            if (in == null && item.path != null) {
                in = new java.io.FileInputStream(item.path);
            }
            if (in == null) return false;
            File file = new File(getFilesDir(), "wallpaper.img");
            out = new FileOutputStream(file);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
            try { out.close(); out = null; } catch (Exception ignored) { }
            try {
                java.io.FileInputStream fin = new java.io.FileInputStream(file);
                try {
                    android.app.WallpaperManager.getInstance(this).setStream(fin);
                } finally {
                    fin.close();
                }
            } catch (Throwable ignored) {
                // Local wallpaper is already saved.
            }
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) { }
            }
            if (out != null) {
                try { out.close(); } catch (Exception ignored) { }
            }
        }
    }


    private class ImageAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return images.size();
        }

        @Override
        public ImageItem getItem(int position) {
            return images.get(position);
        }

        @Override
        public long getItemId(int position) {
            return images.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = getLayoutInflater().inflate(R.layout.item_wallpaper, parent, false);
            }
            ImageView imageView = convertView.findViewById(R.id.wallpaperThumb);
            final ImageItem item = getItem(position);
            imageView.setImageBitmap(null);
            imageView.setTag(item.uri);
            loadThumbnail(imageView, item);
            return convertView;
        }
    }


    private void loadThumbnail(final ImageView imageView, final ImageItem item) {
        final Object tag = item.uri;
        new AsyncTask<Void, Void, Bitmap>() {
            @Override
            protected Bitmap doInBackground(Void... voids) {
                try {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = 8;
                    opts.inPreferredConfig = Bitmap.Config.RGB_565;
                    if (item.path != null) {
                        Bitmap b = BitmapFactory.decodeFile(item.path, opts);
                        if (b != null) return b;
                    }
                    InputStream in = null;
                    try {
                        in = getContentResolver().openInputStream(item.uri);
                        if (in == null) return null;
                        return BitmapFactory.decodeStream(in, null, opts);
                    } finally {
                        if (in != null) try { in.close(); } catch (Exception ignored) { }
                    }
                } catch (Throwable t) {
                    return null;
                }
            }

            @Override
            protected void onPostExecute(Bitmap bitmap) {
                Object current = imageView.getTag();
                if (current != null && current.equals(tag)) {
                    if (bitmap != null) imageView.setImageBitmap(bitmap);
                }
            }
        }.execute();
    }
}
