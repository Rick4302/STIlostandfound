package com.example.stilostandfound;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class FoundItemAdapter extends RecyclerView.Adapter<FoundItemAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(FoundItem item);
    }

    private List<FoundItem> fullList = new ArrayList<>();
    private List<FoundItem> filteredList = new ArrayList<>();
    private final OnItemClickListener listener;

    public FoundItemAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<FoundItem> items) {
        fullList = new ArrayList<>(items);
        filteredList = new ArrayList<>(items);
        notifyDataSetChanged();
    }

    // Filter by search query
    public void filter(String query) {
        filteredList.clear();
        if (query == null || query.trim().isEmpty()) {
            filteredList.addAll(fullList);
        } else {
            String lower = query.toLowerCase().trim();
            for (FoundItem item : fullList) {
                if ((item.getItemName() != null && item.getItemName().toLowerCase().contains(lower))
                        || (item.getLocation() != null && item.getLocation().toLowerCase().contains(lower))
                        || (item.getDescription() != null && item.getDescription().toLowerCase().contains(lower))) {
                    filteredList.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    public boolean isEmpty() {
        return filteredList.isEmpty();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_found, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FoundItem item = filteredList.get(position);

        holder.tvKeyId.setText("Key-ID: " + item.getKeyId());
        holder.tvItemName.setText(item.getItemName());
        holder.tvDateFound.setText("Found: " + item.getDateTimeFound());
        holder.tvLocation.setText(item.getLocation());

        // Load photo off main thread
        loadBase64Image(item.getPhotoBase64(), holder.ivItemPhoto);

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
        String status = item.getStatus();
        holder.tvStatus.setText(status != null ? status.toUpperCase() : "UNKNOWN");
        if ("pending".equalsIgnoreCase(status)) {
            holder.tvStatus.setBackgroundColor(android.graphics.Color.parseColor("#FFF9C4"));
            holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#F57F17"));
        } else {
            holder.tvStatus.setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"));
            holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#2E7D32"));
        }

// Rejected banner
        holder.layoutRejectedBanner.setVisibility(
                item.isHasRejectedClaim() ? View.VISIBLE : View.GONE
        );
    }

    @Override
    public int getItemCount() {
        return filteredList.size();
    }

    private void loadBase64Image(String base64, ImageView imageView) {
        if (base64 == null || base64.isEmpty()) {
            imageView.setImageResource(R.drawable.ic_camera);
            return;
        }
        new Thread(() -> {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                imageView.post(() -> {
                    if (bitmap != null) imageView.setImageBitmap(bitmap);
                    else imageView.setImageResource(R.drawable.ic_camera);
                });
            } catch (Exception e) {
                imageView.post(() -> imageView.setImageResource(R.drawable.ic_camera));
            }
        }).start();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivItemPhoto;
        TextView tvKeyId, tvItemName, tvDateFound, tvLocation;
        TextView tvStatus;
        LinearLayout layoutRejectedBanner;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivItemPhoto  = itemView.findViewById(R.id.ivItemPhoto);
            tvKeyId      = itemView.findViewById(R.id.tvKeyId);
            tvItemName   = itemView.findViewById(R.id.tvItemName);
            tvDateFound  = itemView.findViewById(R.id.tvDateFound);
            tvLocation   = itemView.findViewById(R.id.tvLocation);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            layoutRejectedBanner = itemView.findViewById(R.id.layoutRejectedBanner);
        }
    }
}