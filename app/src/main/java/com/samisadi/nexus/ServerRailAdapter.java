package com.samisadi.nexus;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The vertical/horizontal rail of servers on the far left, Discord style. */
public class ServerRailAdapter extends RecyclerView.Adapter<ServerRailAdapter.ViewHolder> {

    public interface Listener {
        void onServerSelected(TrackerDatabase.Server server);

        void onDirectMessages();
    }

    private static final int TYPE_DM = 0;
    private static final int TYPE_SERVER = 1;

    private final List<TrackerDatabase.Server> servers = new ArrayList<>();
    private final Listener listener;
    private long selectedServerId = -1L;

    public ServerRailAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setServers(List<TrackerDatabase.Server> newServers) {
        servers.clear();
        servers.addAll(newServers);
        notifyDataSetChanged();
    }

    public void setSelected(long serverId) {
        selectedServerId = serverId;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return position == 0 ? TYPE_DM : TYPE_SERVER;
    }

    @Override
    public int getItemCount() {
        return servers.size() + 1; // +1 for the Direct Messages entry
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_server, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_DM) {
            holder.badge.setText("@");
            holder.label.setText("DMs");
            holder.itemView.setSelected(false);
            holder.itemView.setAlpha(1f);
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDirectMessages();
                }
            });
            return;
        }

        final TrackerDatabase.Server server = servers.get(position - 1);
        holder.badge.setText(initialsOf(server.name));
        holder.label.setText(server.name);

        boolean selected = server.id == selectedServerId;
        holder.itemView.setSelected(selected);
        holder.itemView.setAlpha(selected ? 1f : 0.72f);

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onServerSelected(server);
            }
        });
    }

    private static String initialsOf(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "#";
        }
        String[] parts = name.trim().split("\\s+");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < parts.length && i < 2; i++) {
            builder.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return builder.toString();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView badge;
        final TextView label;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            badge = itemView.findViewById(R.id.serverBadge);
            label = itemView.findViewById(R.id.serverLabel);
        }
    }
}
