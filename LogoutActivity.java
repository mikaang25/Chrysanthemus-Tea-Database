package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class LogoutActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_logout);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        TextView btnBack = findViewById(R.id.btnBack);
        TextView tvProfileUsername = findViewById(R.id.tvProfileUsername);
        TextView tvProfileEmail = findViewById(R.id.tvProfileEmail);
        TextView tvProfileRole = findViewById(R.id.tvProfileRole);
        TextView btnLogout = findViewById(R.id.btnLogout);

        // Return to MainActivity
        btnBack.setOnClickListener(v -> finish());

        // Load user info from Firebase Auth + Realtime Database
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            tvProfileEmail.setText(currentUser.getEmail());

            mDatabase.child(currentUser.getUid()).get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.exists()) {
                            String username = snapshot.child("username").getValue() != null
                                    ? snapshot.child("username").getValue().toString()
                                    : "READER";
                            String role = snapshot.child("role").getValue() != null
                                    ? snapshot.child("role").getValue().toString().toUpperCase()
                                    : "READER";

                            tvProfileUsername.setText(username.toUpperCase());
                            tvProfileRole.setText("ROLE: " + role);
                        }
                    });
        } else {
            tvProfileUsername.setText("GUEST READER");
        }

        // Sign out and clear back stack so user cannot press Back into MainActivity
        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            Toast.makeText(this, "Logged out successfully!", Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(LogoutActivity.this, LoginActivity2.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
