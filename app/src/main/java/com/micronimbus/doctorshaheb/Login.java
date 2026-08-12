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
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class Login extends AppCompatActivity {

    private Button login;
    private EditText email, password;
    private TextView register, forgotPassword;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;
    private DatabaseReference databaseRef;

    // The real email behind the "admin" shortcut — change this to whichever
    // account you register and mark as admin
    private static final String ADMIN_EMAIL = "utshokumarmondal@gmail.com";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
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

        login.setOnClickListener(v -> handleLoginClick());
    }

    private void handleLoginClick() {
        String typedEmail = email.getText().toString().trim();
        String userPassword = password.getText().toString().trim();

        if (TextUtils.isEmpty(typedEmail) || TextUtils.isEmpty(userPassword)) {
            Toast.makeText(this, "Credentials cannot be blank", Toast.LENGTH_SHORT).show();
            return;
        }

        // "admin" is translated to the real admin email under the hood
        String actualEmail = typedEmail.equalsIgnoreCase("admin")
                ? ADMIN_EMAIL
                : typedEmail.toLowerCase();

        loginAndSyncRealtimeDatabase(actualEmail, userPassword);
    }

    private void loginAndSyncRealtimeDatabase(String userEmail, String userPassword) {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        login.setEnabled(false);

        mAuth.signInWithEmailAndPassword(userEmail, userPassword)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = mAuth.getCurrentUser().getUid();

                        String encryptedPasswordString = PasswordCipher.encrypt(userPassword);

                        databaseRef.child("Users").child(uid).child("password").setValue(encryptedPasswordString)
                                .addOnCompleteListener(dbTask -> checkIfAdminAndRoute(uid));
                    } else {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        login.setEnabled(true);
                        Toast.makeText(Login.this, "Login Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    // NEW: after successful auth, decide Admin Dashboard vs normal MainActivity
    private void checkIfAdminAndRoute(String uid) {
        databaseRef.child("Users").child(uid).child("isAdmin")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        login.setEnabled(true);

                        Boolean isAdmin = snapshot.getValue(Boolean.class);
                        Intent intent;

                        if (Boolean.TRUE.equals(isAdmin)) {
                            Toast.makeText(Login.this, "Welcome, Admin", Toast.LENGTH_SHORT).show();
                            intent = new Intent(Login.this, AdminDashboardActivity.class);
                        } else {
                            Toast.makeText(Login.this, "Database Encrypted & Synced!", Toast.LENGTH_SHORT).show();
                            intent = new Intent(Login.this, MainActivity.class);
                        }

                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        login.setEnabled(true);
                        // Fall back to normal user flow if the check fails
                        Intent intent = new Intent(Login.this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    }
                });
    }
}