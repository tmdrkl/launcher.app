package app.launcher.prime;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class AppGridAdapter extends RecyclerView.Adapter<AppGridAdapter.VH> {

    public interface Listener {
        void onItemClick(AppEntry entry, int position);
        void onItemLongClick(AppEntry entry, int position);
        void onItemFocused(AppEntry entry, int position);
    }

    private final List<AppEntry> items = new ArrayList<>();
    private final Listener listener;
    private int fixedItemWidthPx = 0;
    private int iconSizePx = 0;
    private boolean showLabels = true;

    public AppGridAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setFixedItemWidthPx(int px) {
        this.fixedItemWidthPx = px;
    }

    public void setIconSizePx(int px) {
        this.iconSizePx = px;
    }

    public void setShowLabels(boolean show) {
        this.showLabels = show;
    }

    public void setItems(List<AppEntry> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public List<AppEntry> getItems() {
        return items;
    }

    public AppEntry getItem(int position) {
        if (position < 0 || position >= items.size()) return null;
        return items.get(position);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app, parent, false);
        WallpaperTheme.tintTree(parent.getContext(), v);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        AppEntry entry = items.get(position);
        if (fixedItemWidthPx > 0) {
            ViewGroup.LayoutParams lp = holder.itemView.getLayoutParams();
            if (lp.width != fixedItemWidthPx) {
                lp.width = fixedItemWidthPx;
                holder.itemView.setLayoutParams(lp);
            }
        }
        if (iconSizePx > 0) {
            ViewGroup.LayoutParams ilp = holder.icon.getLayoutParams();
            if (ilp.width != iconSizePx || ilp.height != iconSizePx) {
                ilp.width = iconSizePx;
                ilp.height = iconSizePx;
                holder.icon.setLayoutParams(ilp);
            }
            holder.label.setTextSize(11);
        }
        holder.label.setText(entry.label);
        holder.label.setVisibility(showLabels ? View.VISIBLE : View.GONE);
        if (entry.type == AppEntry.Type.FOLDER) {
            holder.icon.setImageResource(R.drawable.ic_folder);
            holder.badge.setVisibility(showLabels ? View.VISIBLE : View.GONE);
            holder.badge.setText(String.valueOf(entry.folderApps.size()));
        } else {
            holder.icon.setImageDrawable(entry.icon);
            holder.badge.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && listener != null) {
                listener.onItemClick(items.get(pos), pos);
            }
        });
        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && listener != null) {
                listener.onItemLongClick(items.get(pos), pos);
                return true;
            }
            return false;
        });
        holder.itemView.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onItemFocused(items.get(pos), pos);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView label;
        TextView badge;

        VH(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.appIcon);
            label = itemView.findViewById(R.id.appLabel);
            badge = itemView.findViewById(R.id.badgeText);
        }
    }
}
