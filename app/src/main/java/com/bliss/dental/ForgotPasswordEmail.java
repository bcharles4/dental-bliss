package com.bliss.dental;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordEmail extends AppCompatActivity {

    private EditText etEmail;
    private Button btnSendReset;
    private TextView btnBackToLogin;
    private ProgressDialog progressDialog;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password_email);

        mAuth = FirebaseAuth.getInstance();
        initializeViews();
        setupClickListeners();
    }

    private void initializeViews() {
        etEmail = findViewById(R.id.etEmail);
        btnSendReset = findViewById(R.id.btnSendCode);
        btnBackToLogin = findViewById(R.id.btnBackToLogin);

        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Sending password reset link...");
        progressDialog.setCancelable(false);
    }

    private void setupClickListeners() {
        btnSendReset.setOnClickListener(v -> sendPasswordResetEmail());
        btnBackToLogin.setOnClickListener(v -> finish());
    }

    private void sendPasswordResetEmail() {
        String email = etEmail.getText().toString().trim();

        if (validateEmail(email)) {
            progressDialog.show();

            mAuth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        progressDialog.dismiss();

                        if (task.isSuccessful()) {
                            Toast.makeText(ForgotPasswordEmail.this,
                                    "✅ Password reset link sent!\nCheck your email and follow the link.",
                                    Toast.LENGTH_LONG).show();
                            etEmail.setText("");
                        } else {
                            handleError(task.getException());
                        }
                    });
        }
    }

    private boolean validateEmail(String email) {
        if (email.isEmpty()) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email");
            etEmail.requestFocus();
            return false;
        }
        etEmail.setError(null);
        return true;
    }

    private void handleError(Exception exception) {
        String errorMessage = "Failed to send reset email";
        if (exception != null) {
            String error = exception.getMessage();
            if (error != null) {
                if (error.contains("user-not-found")) {
                    errorMessage = "No account found with this email";
                } else if (error.contains("network")) {
                    errorMessage = "Network error. Check connection";
                } else if (error.contains("invalid-email")) {
                    errorMessage = "Invalid email format";
                }
            }
        }
        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }
}