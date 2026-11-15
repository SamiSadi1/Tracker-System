package com.samisadi.nexus;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * Discord-style home: a server rail on the left, the channel list for the
 * selected server in the middle, and quick actions at the bottom.
 */
public class MainActivity extends AppCompatActivity {

    private TrackerDatabase db;
    private TrackerDatabase.User me;

    private ServerRailAdapter serverAdapter;
    private ChannelAdapter channelAdapter;
    private TextView serverTitle;
    private TextView emptyChannels;
    private LinearLayout channelContainer;
    private LinearLayout noServerHint;

    private long selectedServerId = -1L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = Database.get(this);
        me = db.currentUser();
        if (me == null) {
            startActivity(new Intent(getApplicationContext(), LoginActivity.class));
            finish();
            return;
        }

        TextView meText = findViewById(R.id.meText);
        meText.setText(me.name == null || me.name.isEmpty() ? me.email : me.name);

        serverTitle = findViewById(R.id.serverTitle);
        emptyChannels = findViewById(R.id.emptyChannels);
        channelContainer = findViewById(R.id.channelContainer);
        noServerHint = findViewById(R.id.noServerHint);

        // ---- server rail -------------------------------------------------
        serverAdapter = new ServerRailAdapter(new ServerRailAdapter.Listener() {
            @Override
            public void onServerSelected(TrackerDatabase.Server server) {
                selectedServerId = server.id;
                loadChannels();
            }

            @Override
            public void onDirectMessages() {
                startActivity(new Intent(getApplicationContext(), MessagesActivity.class));
            }
        });

        RecyclerView rail = findViewById(R.id.serverRail);
        rail.setLayoutManager(new LinearLayoutManager(this));
        rail.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        rail.setAdapter(serverAdapter);

        // ---- actions -----------------------------------------------------
        Button createServer = findViewById(R.id.createServerBtn);
        createServer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getApplicationContext(), CreateServerActivity.class));
            }
        });

        Button browse = findViewById(R.id.browseServersBtn);
        browse.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getApplicationContext(), BrowseServersActivity.class));
            }
        });

        Button activity = findViewById(R.id.activityBtn);
        activity.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getApplicationContext(), LocationActivity.class));
            }
        });

        Button signOut = findViewById(R.id.signOutBtn);
        signOut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sync.signOut(MainActivity.this);
                startActivity(new Intent(getApplicationContext(), LoginActivity.class));
                finish();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadServers();
    }

    private void loadServers() {
        List<TrackerDatabase.Server> servers = db.serversFor(me.email);
        serverAdapter.setServers(servers);

        boolean empty = servers.isEmpty();
        noServerHint.setVisibility(empty ? View.VISIBLE : View.GONE);
        channelContainer.setVisibility(empty ? View.GONE : View.VISIBLE);
        serverTitle.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyChannels.setVisibility(View.GONE);

        if (empty) {
            selectedServerId = -1L;
            return;
        }

        // Keep the current selection if it still exists, otherwise pick the first.
        boolean stillThere = false;
        for (TrackerDatabase.Server server : servers) {
            if (server.id == selectedServerId) {
                stillThere = true;
                break;
            }
        }
        if (!stillThere) {
            selectedServerId = servers.get(0).id;
            serverAdapter.setSelected(selectedServerId);
        }
        loadChannels();
    }

    private void loadChannels() {
        if (selectedServerId < 0) {
            return;
        }
        serverAdapter.setSelected(selectedServerId);

        String title = "";
        for (TrackerDatabase.Server server : db.serversFor(me.email)) {
            if (server.id == selectedServerId) {
                title = server.name;
                break;
            }
        }
        serverTitle.setText(title);

        List<TrackerDatabase.Channel> channels = db.channelsFor(selectedServerId);
        channelAdapter = new ChannelAdapter(channels, me.email, db,
                new ChannelAdapter.Listener() {
                    @Override
                    public void onOpenChannel(TrackerDatabase.Channel channel) {
                        Intent intent = new Intent(getApplicationContext(), ChannelActivity.class);
                        intent.putExtra(ChannelActivity.EXTRA_CHANNEL_ID, channel.id);
                        intent.putExtra(ChannelActivity.EXTRA_CHANNEL_NAME, channel.name);
                        intent.putExtra(ChannelActivity.EXTRA_IS_LOCATION,
                                channel.isLocation());
                        startActivity(intent);
                    }
                });

        RecyclerView list = findViewById(R.id.channelList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(channelAdapter);

        emptyChannels.setVisibility(channels.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        loadServers();
    }
}
