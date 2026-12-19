package com.example.myapplication;

import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class LoginActivity2 extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private TextView tvTogglePassword;
    private boolean passwordVisible = false;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login2);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        tvTogglePassword = findViewById(R.id.tvTogglePassword);
        TextView btnLogin = findViewById(R.id.btnLogin);
        TextView tvSignUp = findViewById(R.id.tvSignUp);

        // Underline the sign up link
        tvSignUp.setPaintFlags(tvSignUp.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        // SHOW / HIDE password
        tvTogglePassword.setOnClickListener(v -> togglePassword());

        // LOGIN button
        btnLogin.setOnClickListener(v -> attemptLogin());

        // Pressing "Done" on the keyboard also logs in
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        // Open the dedicated SignUpActivity page
        tvSignUp.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity2.this, SignUpActivity.class));
        });
    }

    private void togglePassword() {
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            tvTogglePassword.setText("HIDE");
        } else {
            etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            tvTogglePassword.setText("SHOW");
        }
        etPassword.setSelection(etPassword.getText().length());
    }

    private void attemptLogin() {
        String inputUser = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (inputUser.isEmpty()) {
            etUsername.setError("Enter your username or email");
            etUsername.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError("Enter your password");
            etPassword.requestFocus();
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("At least 6 characters");
            etPassword.requestFocus();
            return;
        }

        // If user entered an email directly, sign in right away
        if (inputUser.contains("@")) {
            signInWithEmail(inputUser, password, inputUser);
        } else {
            // Check Realtime Database first in case they registered with a custom email
            mDatabase.orderByChild("username").equalTo(inputUser).get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.exists()) {
                            String foundEmail = null;
                            for (DataSnapshot child : snapshot.getChildren()) {
                                Object emailObj = child.child("email").getValue();
                                if (emailObj != null) {
                                    foundEmail = emailObj.toString();
                                    break;
                                }
                            }
                            if (foundEmail != null) {
                                signInWithEmail(foundEmail, password, inputUser);
                            } else {
                                signInWithEmail(inputUser.toLowerCase().replace(" ", "") + "@chrysanthemum.com", password, inputUser);
                            }
                        } else {
                            // Fallback to default @chrysanthemum.com email format
                            signInWithEmail(inputUser.toLowerCase().replace(" ", "") + "@chrysanthemum.com", password, inputUser);
                        }
                    })
                    .addOnFailureListener(e -> {
                        signInWithEmail(inputUser.toLowerCase().replace(" ", "") + "@chrysanthemum.com", password, inputUser);
                    });
        }
    }

    private void signInWithEmail(String email, String password, String fallbackUsername) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            loadUserFromDatabase(user.getUid(), fallbackUsername);
                        }
                    } else {
                        String err = task.getException() != null ? task.getException().getMessage() : "Login failed";
                        Toast.makeText(this, "Login failed: " + err, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void loadUserFromDatabase(String userId, String fallbackUsername) {
        mDatabase.child(userId).get()
                .addOnSuccessListener(snapshot -> {
                    String savedUsername = fallbackUsername;
                    if (snapshot.exists() && snapshot.child("username").getValue() != null) {
                        savedUsername = snapshot.child("username").getValue().toString();
                    }
                    Toast.makeText(this, "Welcome back, " + savedUsername + "!", Toast.LENGTH_SHORT).show();
                    goToMain(savedUsername);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Welcome back, " + fallbackUsername + "!", Toast.LENGTH_SHORT).show();
                    goToMain(fallbackUsername);
                });
    }

    private void goToMain(String username) {
        Intent intent = new Intent(LoginActivity2.this, MainActivity.class);
        intent.putExtra("username", username);
        startActivity(intent);
        finish();
    }
}
