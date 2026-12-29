package com.uitm.findit.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.uitm.findit.databinding.RowTextBinding;

import java.util.ArrayList;
import java.util.List;

/** Senarai teks ringkas untuk claim, QR tag dan notifikasi. */
public class TextRowAdapter extends RecyclerView.Adapter<TextRowAdapter.Holder> {

    public static class Row {
        final int icon;
        final String title;
        final String subtitle;
        final Runnable onClick;
        final Runnable onDelete; // null = tiada butang delete

        public Row(int icon, String title, String subtitle, Runnable onClick, Runnable onDelete) {
            this.icon = icon;
            this.title = title;
            this.subtitle = subtitle;
            this.onClick = onClick;
            this.onDelete = onDelete;
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public void submit(List<Row> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(RowTextBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Row row = rows.get(position);
        holder.binding.icon.setImageResource(row.icon);
        holder.binding.titleText.setText(row.title);
        holder.binding.subtitleText.setText(row.subtitle);
        holder.binding.getRoot().setOnClickListener(v -> row.onClick.run());
        holder.binding.deleteButton.setVisibility(row.onDelete == null ? View.GONE : View.VISIBLE);
        holder.binding.deleteButton.setOnClickListener(v -> {
            if (row.onDelete != null) row.onDelete.run();
        });
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final RowTextBinding binding;

        Holder(RowTextBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
