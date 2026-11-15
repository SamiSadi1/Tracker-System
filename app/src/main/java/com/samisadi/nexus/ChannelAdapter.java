package com.samisadi.nexus;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Channel list for the selected server: "# general", "📍 location", etc. */
public class ChannelAdapter extends RecyclerView.Adapter<ChannelAdapter.ViewHolder> {

    public interface Listener {
        void onOpenChannel(TrackerDatabase.Channel channel);
    }

    private final List<TrackerDatabase.Channel> channels = new ArrayList<>();
    private final Listener listener;
    private final TrackerDatabase db;

    public ChannelAdapter(List<TrackerDatabase.Channel> channels, String myEmail,
                          TrackerDatabase db, Listener listener) {
        this.channels.addAll(channels);
        this.listener = listener;
        this.db = db;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_channel, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final TrackerDatabase.Channel channel = channels.get(position);

        holder.name.setText((channel.isLocation() ? "📍 " : "# ") + channel.name);

        TrackerDatabase.ChannelSummary summary = db.channelSummary(channel.id);
        if (summary == null) {
            holder.preview.setText(channel.isLocation()
                    ? "Share where you are" : "No messages yet");
        } else {
            holder.preview.setText(summary.preview);
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOpenChannel(channel);
            }
        });
    }

    @Override
    public int getItemCount() {
        return channels.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView preview;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.channelName);
            preview = itemView.findViewById(R.id.channelPreview);
        }
    }
}
