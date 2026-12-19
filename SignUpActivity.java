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
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class SignUpActivity extends AppCompatActivity {

    private EditText etSignUpUsername, etSignUpEmail, etSignUpPassword;
    private TextView tvSignUpTogglePassword;
    private boolean passwordVisible = false;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        etSignUpUsername = findViewById(R.id.etSignUpUsername);
        etSignUpEmail = findViewById(R.id.etSignUpEmail);
        etSignUpPassword = findViewById(R.id.etSignUpPassword);
        tvSignUpTogglePassword = findViewById(R.id.tvSignUpTogglePassword);
        TextView btnCreateAccount = findViewById(R.id.btnCreateAccount);
        TextView tvGoToLogin = findViewById(R.id.tvGoToLogin);

        tvGoToLogin.setPaintFlags(tvGoToLogin.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        // SHOW / HIDE password
        tvSignUpTogglePassword.setOnClickListener(v -> togglePassword());

        // SIGN UP button
        btnCreateAccount.setOnClickListener(v -> registerNewUser());

        // Pressing "Done" on keyboard also signs up
        etSignUpPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                registerNewUser();
                return true;
            }
            return false;
        });

        // Go back to LoginActivity2
        tvGoToLogin.setOnClickListener(v -> finish());
    }

    private void togglePassword() {
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            etSignUpPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            tvSignUpTogglePassword.setText("HIDE");
        } else {
            etSignUpPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            tvSignUpTogglePassword.setText("SHOW");
        }
        etSignUpPassword.setSelection(etSignUpPassword.getText().length());
    }

    private void registerNewUser() {
        String username = etSignUpUsername.getText().toString().trim();
        String rawEmail = etSignUpEmail.getText().toString().trim();
        String password = etSignUpPassword.getText().toString();

        if (username.isEmpty()) {
            etSignUpUsername.setError("Enter a username");
            etSignUpUsername.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            etSignUpPassword.setError("Enter a password");
            etSignUpPassword.requestFocus();
            return;
        }
        if (password.length() < 6) {
            etSignUpPassword.setError("At least 6 characters");
            etSignUpPassword.requestFocus();
            return;
        }

        // Use real email if provided, otherwise generate @chrysanthemum.com so LoginActivity2 still works with username
        String authEmail = rawEmail.isEmpty()
                ? username.toLowerCase().replace(" ", "") + "@chrysanthemum.com"
                : rawEmail;

        mAuth.createUserWithEmailAndPassword(authEmail, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            saveUserToDatabase(user.getUid(), username, authEmail);
                        }
                    } else {
                        String err = task.getException() != null ? task.getException().getMessage() : "Sign up failed";
                        Toast.makeText(this, err, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToDatabase(String userId, String username, String email) {
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("username", username);
        userMap.put("email", email);
        userMap.put("role", "reader");

        mDatabase.child(userId).setValue(userMap)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Welcome to Chrysanthemus Tea, " + username + "!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(SignUpActivity.this, MainActivity.class);
                    intent.putExtra("username", username);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Database error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
