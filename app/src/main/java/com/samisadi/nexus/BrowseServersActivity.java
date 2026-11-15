package com.samisadi.nexus;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Discover servers that exist on this device and join them. */
public class BrowseServersActivity extends AppCompatActivity {

    private TrackerDatabase db;
    private TrackerDatabase.User me;
    private RecyclerView list;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_browse_servers);

        db = Database.get(this);
        me = db.currentUser();
        if (me == null) {
            startActivity(new Intent(getApplicationContext(), LoginActivity.class));
            finish();
            return;
        }

        list = findViewById(R.id.browseList);
        list.setLayoutManager(new LinearLayoutManager(this));
        empty = findViewById(R.id.browseEmpty);

        Button back = findViewById(R.id.backBtn);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        refresh();
    }

    private void refresh() {
        List<TrackerDatabase.Server> servers = db.discoverableServers(me.email);
        empty.setVisibility(servers.isEmpty() ? View.VISIBLE : View.GONE);
        list.setAdapter(new Adapter(servers));
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.Holder> {

        private final List<TrackerDatabase.Server> servers;

        Adapter(List<TrackerDatabase.Server> servers) {
            this.servers = servers;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_browse_server, parent, false);
            return new Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            final TrackerDatabase.Server server = servers.get(position);
            holder.name.setText(server.name);
            holder.detail.setText(db.memberCount(server.id) + " members");
            holder.join.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    db.joinServer(server.id, me.email);
                    Toast.makeText(BrowseServersActivity.this,
                            "Joined " + server.name, Toast.LENGTH_SHORT).show();
                    refresh();
                }
            });
        }

        @Override
        public int getItemCount() {
            return servers.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView name;
            final TextView detail;
            final Button join;

            Holder(@NonNull View itemView) {
                super(itemView);
                name = itemView.findViewById(R.id.browseServerName);
                detail = itemView.findViewById(R.id.browseServerDetail);
                join = itemView.findViewById(R.id.joinBtn);
            }
        }
    }
}
