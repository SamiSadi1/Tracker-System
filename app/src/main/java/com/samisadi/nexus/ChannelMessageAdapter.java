package com.samisadi.nexus;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Channel timeline. Two kinds of entry:
 *  - plain text message
 *  - location card (coordinates + address + "Open in Maps" tap target)
 */
public class ChannelMessageAdapter extends RecyclerView.Adapter<ChannelMessageAdapter.ViewHolder> {

    private final List<TrackerDatabase.ChannelMessage> messages = new ArrayList<>();
    private final String myEmail;

    public ChannelMessageAdapter(String myEmail) {
        this.myEmail = myEmail;
    }

    public void setMessages(List<TrackerDatabase.ChannelMessage> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_channel_message, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final TrackerDatabase.ChannelMessage message = messages.get(position);
        boolean mine = message.sender.equalsIgnoreCase(myEmail);

        holder.sender.setText(message.senderName == null || message.senderName.isEmpty()
                ? message.sender : message.senderName);
        holder.sender.setVisibility(mine ? View.GONE : View.VISIBLE);

        holder.time.setText(DateFormat.getTimeInstance(DateFormat.SHORT)
                .format(new Date(message.sentAt)));

        if (message.hasLocation()) {
            // ---- location card ----
            holder.body.setVisibility(View.GONE);
            holder.locationCard.setVisibility(View.VISIBLE);

            String coordinates = String.format(Locale.US, "%.5f, %.5f",
                    message.latitude, message.longitude);
            holder.coordinates.setText(coordinates);

            String address = message.address == null ? "" : message.address.trim();
            holder.address.setText(address.isEmpty() ? "Shared location" : address);

            if (!message.body.trim().isEmpty()) {
                holder.note.setVisibility(View.VISIBLE);
                holder.note.setText(message.body);
            } else {
                holder.note.setVisibility(View.GONE);
            }

            holder.locationCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openInMaps(v.getContext(), message.latitude, message.longitude);
                }
            });
        } else {
            holder.body.setVisibility(View.VISIBLE);
            holder.locationCard.setVisibility(View.GONE);
            holder.body.setText(message.body);
        }

        holder.body.setBackgroundResource(mine
                ? R.drawable.bg_bubble_mine
                : R.drawable.bg_bubble_theirs);

        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) holder.bubble.getLayoutParams();
        params.gravity = mine ? Gravity.END : Gravity.START;
        holder.bubble.setLayoutParams(params);

        LinearLayout.LayoutParams timeParams =
                (LinearLayout.LayoutParams) holder.time.getLayoutParams();
        timeParams.gravity = mine ? Gravity.END : Gravity.START;
        holder.time.setLayoutParams(timeParams);
    }

    /** Opens the shared coordinates in a map app (geo: intent, no API key needed). */
    private static void openInMaps(Context context, Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            return;
        }
        String uri = "geo:" + latitude + "," + longitude
                + "?q=" + latitude + "," + longitude
                + "(" + Uri.encode("Shared location") + ")";
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            // No map app installed — fall back to the web.
            try {
                context.startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://maps.google.com/?q=" + latitude + "," + longitude))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {
                // nothing more we can do
            }
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout bubble;
        final TextView sender;
        final TextView body;
        final TextView time;
        final LinearLayout locationCard;
        final TextView coordinates;
        final TextView address;
        final TextView note;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            bubble = itemView.findViewById(R.id.bubble);
            sender = itemView.findViewById(R.id.senderName);
            body = itemView.findViewById(R.id.channelMessageBody);
            time = itemView.findViewById(R.id.channelMessageTime);
            locationCard = itemView.findViewById(R.id.locationCard);
            coordinates = itemView.findViewById(R.id.locationCoordinates);
            address = itemView.findViewById(R.id.locationAddress);
            note = itemView.findViewById(R.id.locationNote);
        }
    }
}
