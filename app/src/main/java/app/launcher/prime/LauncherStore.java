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

    // Home quick apps (fixed slots: 0=Left,1=Right,2=Up,3=Down,4=Center)
    public List<String> getHomeApps() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HOME_APPS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String v = arr.optString(i, null);
                if (v != null && !v.isEmpty()) out.add(v);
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
}
