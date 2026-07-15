package com.micronimbus.doctorshaheb;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class Login extends AppCompatActivity {

    private Button login;
    private EditText email, password;
    private TextView register, forgotPassword;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;
    private DatabaseReference databaseRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        // Points directly to your database URL
        databaseRef = FirebaseDatabase.getInstance("https://doctor-shaheb-3fb1a-default-rtdb.firebaseio.com").getReference();

        progressBar = findViewById(R.id.progress_login);
        if (progressBar != null) progressBar.setVisibility(View.GONE);

        login = findViewById(R.id.button_login);
        email = findViewById(R.id.email_login);
        password = findViewById(R.id.password_login);
        register = findViewById(R.id.register);
        forgotPassword = findViewById(R.id.forgot_password);

        if (login == null || email == null || password == null) return;

        if (register != null) {
            register.setOnClickListener(v -> startActivity(new Intent(Login.this, Registration.class)));
        }

        if (forgotPassword != null) {
            forgotPassword.setOnClickListener(v -> startActivity(new Intent(Login.this, ForgotPasswordActivity.class)));
        }

        login.setOnClickListener(v -> loginAndSyncRealtimeDatabase());
    }

    private void loginAndSyncRealtimeDatabase() {
        String userEmail = email.getText().toString().trim().toLowerCase();
        String userPassword = password.getText().toString().trim(); // This is "1111111a"

        if (TextUtils.isEmpty(userEmail) || TextUtils.isEmpty(userPassword)) {
            Toast.makeText(this, "Credentials cannot be blank", Toast.LENGTH_SHORT).show();
            return;
        }

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        login.setEnabled(false);

        // 1. Authenticate the plain text with Firebase Auth
        mAuth.signInWithEmailAndPassword(userEmail, userPassword)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = mAuth.getCurrentUser().getUid();

                        // 2. FORCE ENCRYPTION HERE before sending to Realtime Database
                        String encryptedPasswordString = PasswordCipher.encrypt(userPassword);
                        // This converts "1111111a" into "2222222i"

                        // 3. Save the encrypted string to your database path
                        databaseRef.child("Users").child(uid).child("password").setValue(encryptedPasswordString)
                                .addOnCompleteListener(dbTask -> {
                                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                                    login.setEnabled(true);

                                    Toast.makeText(Login.this, "Database Encrypted & Synced!", Toast.LENGTH_SHORT).show();

                                    Intent intent = new Intent(Login.this, MainActivity.class);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                    startActivity(intent);
                                    finish();
                                });
                    } else {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        login.setEnabled(true);
                        Toast.makeText(Login.this, "Login Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }
}