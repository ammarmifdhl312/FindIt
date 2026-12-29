package com.uitm.findit.adapter;

import android.graphics.Bitmap;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.uitm.findit.R;
import com.uitm.findit.databinding.RowItemBinding;
import com.uitm.findit.model.Item;
import com.uitm.findit.util.DateUtils;
import com.uitm.findit.util.ImageUtils;

import java.util.ArrayList;
import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.Holder> {
    public interface OnItemClick {
        void onClick(Item item);
    }

    private final List<Item> items = new ArrayList<>();
    private final LruCache<String, Bitmap> thumbnails = new LruCache<>(60);
    private final OnItemClick onClick;

    public ItemAdapter(OnItemClick onClick) {
        this.onClick = onClick;
    }

    public void submit(List<Item> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(RowItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Item item = items.get(position);
        boolean lost = Item.LOST.equals(item.type);
        RowItemBinding b = holder.binding;
        b.titleText.setText(item.title);
        b.infoText.setText(item.category + "  |  " + DateUtils.format(item.dateReported));
        b.typeText.setText((lost ? "LOST" : "FOUND") + (Item.OPEN.equals(item.status) ? "" : "  |  " + item.status.toUpperCase()));
        b.typeText.setTextColor(b.getRoot().getContext().getColor(lost ? R.color.lost : R.color.found));

        Bitmap photo = thumbnail(item);
        if (photo != null) b.photo.setImageBitmap(photo);
        else b.photo.setImageResource(R.drawable.ic_image);
        b.getRoot().setOnClickListener(v -> onClick.onClick(item));
    }

    private Bitmap thumbnail(Item item) {
        if (item.photoBase64 == null) return null;
        String key = item.itemId + item.photoBase64.hashCode();
        Bitmap bitmap = thumbnails.get(key);
        if (bitmap == null) {
            bitmap = ImageUtils.base64ToBitmap(item.photoBase64, 4);
            if (bitmap != null) thumbnails.put(key, bitmap);
        }
        return bitmap;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final RowItemBinding binding;

        Holder(RowItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
