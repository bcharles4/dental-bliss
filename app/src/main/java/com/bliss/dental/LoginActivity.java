package com.bliss.dental;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    // UI Components
    private EditText etEmail, etPassword;
    private ImageView btnClearEmail, btnTogglePassword;
    private TextView tvEmailError, tvPasswordError;
    private Button btnLogin, btnFaceLogin;
    private CheckBox rememberMeCheckbox;
    private ProgressBar progressBar;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    // SharedPreferences for Remember Me
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "LoginPrefs";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_PASSWORD = "password";
    private static final String KEY_REMEMBER = "remember";

    // Constants
    private static final String TAG = "LoginActivity";
    private boolean isPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        // Initialize UI Components
        initializeViews();

        // Check if user is already logged in
        checkExistingLogin();

        // Load saved credentials if Remember Me was checked
        loadSavedCredentials();

        // Set up click listeners
        setupClickListeners();

        // Set up text change listeners for real-time validation
        setupTextChangeListeners();
    }

    private void initializeViews() {
        // EditTexts
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        // Buttons
        btnLogin = findViewById(R.id.btnLogin);
        btnFaceLogin = findViewById(R.id.btnFaceLogin);

        // Image buttons
        btnClearEmail = findViewById(R.id.btnClearEmail);
        btnTogglePassword = findViewById(R.id.btnTogglePassword);

        // Error TextViews
        tvEmailError = findViewById(R.id.tvEmailError);
        tvPasswordError = findViewById(R.id.tvPasswordError);

        // Other components
        rememberMeCheckbox = findViewById(R.id.rememberMeCheckbox);
        progressBar = findViewById(R.id.progressBar);
    }

    private void checkExistingLogin() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            // User is already logged in, redirect to dashboard
            navigateToDashboard();
        }
    }

    private void loadSavedCredentials() {
        boolean rememberMe = sharedPreferences.getBoolean(KEY_REMEMBER, false);
        if (rememberMe) {
            String savedEmail = sharedPreferences.getString(KEY_EMAIL, "");
            String savedPassword = sharedPreferences.getString(KEY_PASSWORD, "");

            etEmail.setText(savedEmail);
            etPassword.setText(savedPassword);
            rememberMeCheckbox.setChecked(true);

            // Show clear button if email has text
            if (!savedEmail.isEmpty()) {
                btnClearEmail.setVisibility(View.VISIBLE);
            }
        }
    }

    private void setupClickListeners() {
        // Login Button
        btnLogin.setOnClickListener(v -> {
            hideKeyboard();
            attemptLogin();
        });

        // Forgot Password
        findViewById(R.id.ForgotPassword).setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, ForgotPasswordEmail.class));
        });

        // Face Recognition Login
        btnFaceLogin.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, FaceLoginActivity.class));
        });

        // Register Link
        findViewById(R.id.textRegister).setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            finish();
        });

        // Clear Email Button
        btnClearEmail.setOnClickListener(v -> {
            etEmail.setText("");
            btnClearEmail.setVisibility(View.GONE);
            etEmail.requestFocus();
        });

        // Toggle Password Visibility
        btnTogglePassword.setOnClickListener(v -> {
            togglePasswordVisibility();
        });
    }

    private void setupTextChangeListeners() {
        // Email text change listener
        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Show/hide clear button
                btnClearEmail.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);

                // Clear error when user starts typing
                if (tvEmailError.getVisibility() == View.VISIBLE) {
                    clearEmailError();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Password text change listener
        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Clear error when user starts typing
                if (tvPasswordError.getVisibility() == View.VISIBLE) {
                    clearPasswordError();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void togglePasswordVisibility() {
        if (isPasswordVisible) {
            // Hide password
            etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            btnTogglePassword.setImageResource(R.drawable.ic_visibility_off);
            isPasswordVisible = false;
        } else {
            // Show password
            etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            btnTogglePassword.setImageResource(R.drawable.ic_visibility);
            isPasswordVisible = true;
        }

        // Move cursor to end
        etPassword.setSelection(etPassword.getText().length());
    }

    private void attemptLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        // Validate inputs
        if (!validateEmail() || !validatePassword()) {
            return;
        }

        // Show progress
        showProgress(true);

        // Attempt login
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Login successful
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            saveCredentialsIfRemembered();
                            updateLastLogin(user.getUid());
                            navigateToDashboard();
                        }
                    } else {
                        // Login failed
                        showProgress(false);
                        handleLoginError(task.getException());
                    }
                });
    }

    private void saveCredentialsIfRemembered() {
        if (rememberMeCheckbox.isChecked()) {
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString(KEY_EMAIL, etEmail.getText().toString().trim());
            editor.putString(KEY_PASSWORD, etPassword.getText().toString().trim());
            editor.putBoolean(KEY_REMEMBER, true);
            editor.apply();
        } else {
            // Clear saved credentials
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.remove(KEY_EMAIL);
            editor.remove(KEY_PASSWORD);
            editor.putBoolean(KEY_REMEMBER, false);
            editor.apply();
        }
    }

    private void updateLastLogin(String userId) {
        db.collection("users").document(userId)
                .update("lastLogin", System.currentTimeMillis())
                .addOnFailureListener(e -> Log.e(TAG, "Error updating last login: " + e.getMessage()));
    }

    private void navigateToDashboard() {
        Toast.makeText(LoginActivity.this, "Login successful!", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean validateEmail() {
        String email = etEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            showEmailError("Email is required");
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showEmailError("Enter a valid email address");
            return false;
        }

        clearEmailError();
        return true;
    }

    private boolean validatePassword() {
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(password)) {
            showPasswordError("Password is required");
            return false;
        }

        if (password.length() < 6) {
            showPasswordError("Password must be at least 6 characters");
            return false;
        }

        clearPasswordError();
        return true;
    }

    private void showEmailError(String error) {
        tvEmailError.setText(error);
        tvEmailError.setVisibility(View.VISIBLE);
    }

    private void clearEmailError() {
        tvEmailError.setVisibility(View.GONE);
    }

    private void showPasswordError(String error) {
        tvPasswordError.setText(error);
        tvPasswordError.setVisibility(View.VISIBLE);
    }

    private void clearPasswordError() {
        tvPasswordError.setVisibility(View.GONE);
    }

    private void handleLoginError(Exception exception) {
        String errorMessage = "Login failed. Please try again.";

        if (exception != null) {
            String error = exception.getMessage();

            if (error != null) {
                if (error.contains("no user record")) {
                    errorMessage = "No account found with this email.";
                } else if (error.contains("password is invalid")) {
                    errorMessage = "Incorrect password. Please try again.";
                } else if (error.contains("network error")) {
                    errorMessage = "Network error. Please check your connection.";
                } else if (error.contains("too many requests")) {
                    errorMessage = "Too many attempts. Please try again later.";
                } else if (error.contains("invalid email")) {
                    errorMessage = "Invalid email format.";
                } else if (error.contains("user disabled")) {
                    errorMessage = "This account has been disabled.";
                }
            }
        }

        Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
    }

    private void showProgress(boolean show) {
        if (show) {
            progressBar.setVisibility(View.VISIBLE);
            btnLogin.setEnabled(false);
            btnFaceLogin.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            btnLogin.setEnabled(true);
            btnFaceLogin.setEnabled(true);
        }
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up
        showProgress(false);
    }

    @Override
    public void onBackPressed() {
        // Exit app on back press from login screen
        moveTaskToBack(true);
        finish();
    }
}