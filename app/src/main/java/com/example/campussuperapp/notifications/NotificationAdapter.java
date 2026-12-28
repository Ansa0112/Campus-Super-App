package com.example.campussuperapp.notifications;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campussuperapp.R;
import com.example.campussuperapp.common.TimeUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    private final List<NotificationItem> items = new ArrayList<>();

    public void setData(@NonNull List<NotificationItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotificationItem item = items.get(position);
        holder.tvTitle.setText(item.getTitle());
        holder.tvMessage.setText(item.getMessage());
        holder.tvTime.setText(TimeUtils.timeAgo(new Date(item.getTimestamp())));

        String type = item.getType() != null ? item.getType() : "General";
        holder.tvTypeBadge.setText(type.toUpperCase());

        int colorRes;
        switch (type) {
            case "Announcement":
                colorRes = R.color.ae_navy;
                break;
            case "Event":
                colorRes = R.color.ae_green;
                break;
            case "Complaint":
                colorRes = R.color.ae_orange;
                break;
            default:
                colorRes = R.color.ae_accent;
                break;
        }

        int color = ContextCompat.getColor(holder.itemView.getContext(), colorRes);
        holder.vStrip.setBackgroundColor(color);
        holder.tvTypeBadge.setTextColor(color);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        View vStrip;
        TextView tvTypeBadge, tvTitle, tvMessage, tvTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            vStrip = itemView.findViewById(R.id.vStrip);
            tvTypeBadge = itemView.findViewById(R.id.tvTypeBadge);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
    }
}
