package com.samisadi.nexus;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

/** Creates a server with a #general and a #location channel. */
public class CreateServerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_server);

        final TrackerDatabase db = Database.get(this);
        final TrackerDatabase.User me = db.currentUser();
        if (me == null) {
            startActivity(new Intent(getApplicationContext(), LoginActivity.class));
            finish();
            return;
        }

        final EditText name = findViewById(R.id.serverNameInput);

        Button create = findViewById(R.id.createServerConfirmBtn);
        create.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String serverName = name.getText().toString().trim();
                if (serverName.isEmpty()) {
                    name.setError("Give your server a name");
                    return;
                }
                db.createServer(serverName, me.email);
                Toast.makeText(CreateServerActivity.this,
                        "Server created with #general and #location", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(getApplicationContext(), MainActivity.class));
                finish();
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
}
