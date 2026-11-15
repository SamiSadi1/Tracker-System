package com.samisadi.nexus;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A single channel: plain messages plus shared locations in the same timeline.
 *
 * This is where the two halves of the app meet — you chat, and you can drop your
 * position into the conversation with one tap, so it is always visible in context
 * rather than hidden on a separate screen.
 */
public class ChannelActivity extends AppCompatActivity {

    public static final String EXTRA_CHANNEL_ID = "channel_id";
    public static final String EXTRA_CHANNEL_NAME = "channel_name";
    public static final String EXTRA_IS_LOCATION = "is_location";

    private static final int LOCATION_REQUEST_CODE = 20001;

    private TrackerDatabase db;
    private TrackerDatabase.User me;
    private long channelId;
    private String channelName;
    private boolean isLocationChannel;

    private ChannelMessageAdapter adapter;
    private RecyclerView messageList;
    private EditText input;
    private FusedLocationProviderClient fusedClient;
    private final ExecutorService geocodeExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_channel);

        db = Database.get(this);
        me = db.currentUser();
        if (me == null) {
            startActivity(new Intent(getApplicationContext(), LoginActivity.class));
            finish();
            return;
        }

        channelId = getIntent().getLongExtra(EXTRA_CHANNEL_ID, -1L);
        channelName = getIntent().getStringExtra(EXTRA_CHANNEL_NAME);
        isLocationChannel = getIntent().getBooleanExtra(EXTRA_IS_LOCATION, false);
        if (channelId < 0) {
            finish();
            return;
        }
        if (channelName == null) {
            channelName = "channel";
        }

        fusedClient = LocationServices.getFusedLocationProviderClient(this);

        TextView title = findViewById(R.id.channelTitle);
        title.setText((isLocationChannel ? "📍 " : "# ") + channelName);

        TextView subtitle = findViewById(R.id.channelSubtitle);
        subtitle.setText(isLocationChannel
                ? "Shared positions appear here"
                : "Messages and shared locations");

        adapter = new ChannelMessageAdapter(me.email);
        messageList = findViewById(R.id.channelMessageList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        messageList.setLayoutManager(layoutManager);
        messageList.setAdapter(adapter);

        input = findViewById(R.id.channelInput);

        Button send = findViewById(R.id.channelSendBtn);
        send.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendText();
            }
        });

        Button shareLocation = findViewById(R.id.shareLocationBtn);
        shareLocation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareCurrentLocation();
            }
        });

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
        loadMessages();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        geocodeExecutor.shutdown();
    }

    private void loadMessages() {
        List<TrackerDatabase.ChannelMessage> messages = db.channelMessages(channelId);
        adapter.setMessages(messages);
        if (!messages.isEmpty()) {
            messageList.scrollToPosition(messages.size() - 1);
        }
    }

    private void sendText() {
        String body = input.getText().toString().trim();
        if (body.isEmpty()) {
            return;
        }
        db.postChannelMessage(channelId, me.email, displayName(), body);
        input.setText("");
        loadMessages();

        if (Sync.isCloudEnabled()) {
            Sync.sendChannelMessage(this, channelId, displayName(), body,
                    null, null, null, null);
        }
    }

    // ------------------------------------------------------------------
    // Location sharing
    // ------------------------------------------------------------------

    private void shareCurrentLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_REQUEST_CODE);
            return;
        }
        fetchAndShare();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchAndShare();
            } else {
                Toast.makeText(this, "Location permission is needed to share a position.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void fetchAndShare() {
        Toast.makeText(this, "Getting your position…", Toast.LENGTH_SHORT).show();

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        fusedClient.getLastLocation().addOnSuccessListener(
                new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(final Location location) {
                        if (location == null) {
                            Toast.makeText(ChannelActivity.this,
                                    "No position yet — try again in a moment.",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        final double lat = location.getLatitude();
                        final double lng = location.getLongitude();

                        geocodeExecutor.execute(new Runnable() {
                            @Override
                            public void run() {
                                final String address = resolveAddress(lat, lng);
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        db.postChannelLocation(channelId, me.email,
                                                displayName(), "", lat, lng, address);
                                        // Keep the standalone tracker in sync too, so the
                                        // location tab shows the same position.
                                        db.saveLocation(me.email, lat, lng, address);
                                        loadMessages();

                                        if (Sync.isCloudEnabled()) {
                                            Sync.sendChannelMessage(ChannelActivity.this,
                                                    channelId, displayName(), "",
                                                    lat, lng, address, null);
                                            Sync.publishLocation(ChannelActivity.this,
                                                    me.email, displayName(), lat, lng, address);
                                        }
                                    }
                                });
                            }
                        });
                    }
                });
    }

    private String resolveAddress(double latitude, double longitude) {
        if (!Geocoder.isPresent()) {
            return "";
        }
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            @SuppressWarnings("deprecation")
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses == null || addresses.isEmpty()) {
                return "";
            }
            Address address = addresses.get(0);
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i <= address.getMaxAddressLineIndex(); i++) {
                if (i > 0) {
                    builder.append(", ");
                }
                builder.append(address.getAddressLine(i));
            }
            return builder.toString();
        } catch (IllegalArgumentException | IOException e) {
            return "";
        }
    }

    private String displayName() {
        return me.name == null || me.name.trim().isEmpty() ? me.email : me.name;
    }
}
