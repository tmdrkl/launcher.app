package app.launcher.prime;

import android.content.ComponentName;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.List;

public class AppEntry {
    public enum Type { APP, FOLDER }

    public final Type type;
    public String label;
    public ComponentName component; // for APP
    public Drawable icon;           // for APP
    public String folderId;         // for FOLDER
    public final List<String> folderApps = new ArrayList<>(); // component keys

    private AppEntry(Type type) {
        this.type = type;
    }

    public static AppEntry app(String label, ComponentName component, Drawable icon) {
        AppEntry e = new AppEntry(Type.APP);
        e.label = label;
        e.component = component;
        e.icon = icon;
        return e;
    }

    public static AppEntry folder(String folderId, String label, List<String> apps) {
        AppEntry e = new AppEntry(Type.FOLDER);
        e.folderId = folderId;
        e.label = label;
        if (apps != null) e.folderApps.addAll(apps);
        return e;
    }

    public String key() {
        if (type == Type.APP && component != null) {
            return component.flattenToString();
        }
        return "folder:" + folderId;
    }
}
