package com.samisadi.nexus;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Toast;

import com.samisadi.nexus.Sync;
import com.samisadi.nexus.TrackerDatabase;

/** Registration screen. Backed by the on-device database (no Firebase). */
public class RegisterActivity extends AppCompatActivity {

    EditText fullName, email, password, phone;
    Button registerBtn, goToLogin;
    TrackerDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = com.samisadi.nexus.Database.get(this);

        fullName = findViewById(R.id.registerName);
        email = findViewById(R.id.registerEmail);
        password = findViewById(R.id.registerPassword);
        phone = findViewById(R.id.registerPhone);
        registerBtn = findViewById(R.id.registerBtn);
        goToLogin = findViewById(R.id.gotoLogin);



        registerBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean fieldsValid = checkField(fullName) & checkField(email)
                        & checkField(password) & checkField(phone);
                if (!fieldsValid) {
                    return;
                }

                registerBtn.setEnabled(false);
                Sync.authenticate(RegisterActivity.this,
                        email.getText().toString(),
                        password.getText().toString(),
                        fullName.getText().toString(),
                        "",
                        phone.getText().toString(),
                        true,
                        new Sync.Callback<TrackerDatabase.User>() {
                            @Override
                            public void onSuccess(TrackerDatabase.User user) {
                                registerBtn.setEnabled(true);
                                Toast.makeText(RegisterActivity.this,
                                        "Account created successfully", Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(getApplicationContext(),
                                        MainActivity.class));
                                finish();
                            }

                            @Override
                            public void onError(String message) {
                                registerBtn.setEnabled(true);
                                email.setError(message);
                                Toast.makeText(RegisterActivity.this,
                                        message, Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });

        goToLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getApplicationContext(), LoginActivity.class));
                finish();
            }
        });
    }

    /** Validates one field; every field is checked, nothing is overwritten. */
    public boolean checkField(EditText textField) {
        if (textField.getText().toString().trim().isEmpty()) {
            textField.setError("Error");
            return false;
        }
        textField.setError(null);
        return true;
    }
}
