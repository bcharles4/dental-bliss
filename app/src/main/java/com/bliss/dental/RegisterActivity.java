package com.bliss.dental;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bliss.dental.R;
import com.google.firebase.auth.FirebaseUser;

public class RegisterActivity extends AppCompatActivity {
    private EditText inputName, inputEmail,inputPhone, inputPassword, inputConfirmPass;
    private Button btnRegister;
    private FirebaseAuthManager authManager;
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        initializeViews();
        authManager = new FirebaseAuthManager();

        btnRegister.setOnClickListener(v -> registerUser());

        // Set click listener for login text
        TextView textLogin = findViewById(R.id.textreg);
        textLogin.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void initializeViews() {
        inputName = findViewById(R.id.inputName);
        inputEmail = findViewById(R.id.inputEmail);
        inputPassword = findViewById(R.id.inputPassword);
        inputConfirmPass = findViewById(R.id.inputconfirmPass);
        btnRegister = findViewById(R.id.btnRegister);
        inputPhone = findViewById(R.id.inputPhone);
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Please wait...");
        progressDialog.setCancelable(false);
    }

    private void registerUser() {
        String name = inputName.getText().toString().trim();
        String email = inputEmail.getText().toString().trim();
        String phone = inputPhone.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();
        String confirmPassword = inputConfirmPass.getText().toString().trim();

        if (validateInputs(name, phone, email, password, confirmPassword)) {
            progressDialog.show();

            authManager.registerUser(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // User registered successfully, now save user data
                            FirebaseUser firebaseUser = authManager.getCurrentUser();
                            if (firebaseUser != null) {
                                User user = new User(name, email, phone);
                                user.setUserId(firebaseUser.getUid());

                                authManager.saveUserData(user)
                                        .addOnCompleteListener(saveTask -> {
                                            progressDialog.dismiss();
                                            if (saveTask.isSuccessful()) {
                                                // Navigate to face registration
                                                Intent intent = new Intent(RegisterActivity.this, FaceRegistrationActivity.class);
                                                intent.putExtra("userId", firebaseUser.getUid());
                                                startActivity(intent);
                                                finish();
                                            } else {
                                                Toast.makeText(RegisterActivity.this, "Failed to save user data", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                            }
                        } else {
                            progressDialog.dismiss();
                            Toast.makeText(RegisterActivity.this, "Registration failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private boolean validateInputs(String name, String phone, String email, String password, String confirmPassword){

        if (name.isEmpty()) {
            inputName.setError("Name is required");
            return false;
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            inputEmail.setError("Valid email is required");
            return false;
        }

        if (password.isEmpty() || password.length() < 6) {
            inputPassword.setError("Password must be at least 6 characters");
            return false;
        }

        if (!password.equals(confirmPassword)) {
            inputConfirmPass.setError("Passwords do not match");
            return false;
        }

        if (phone.isEmpty()) {
            inputPhone.setError("Phone number is required");
            return false;
        }

        if (!phone.matches("^09\\d{9}$")) {
            inputPhone.setError("Enter a valid PH phone number");
            return false;
        }


        return true;
    }
}