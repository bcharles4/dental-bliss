package com.bliss.dental;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bliss.dental.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private static final String TAG = "DashboardActivity";

    private TextView welcomeText, appointmentDate, appointmentTime, appointmentService, appointmentStatus;
    private Button btnBookAppointment, btnAppointmentStatus, btnMedicalHistory, btnServices, btnAboutUs, btnMakePayment,
            btnLogout, btnFaceRegistration, btnTerms;
    private ImageView chatbotIcon;
    private TextView appointmentDentist;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    // Face login data
    private String faceUserId, faceUserName, faceUserEmail;
    private boolean isFaceLogin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        Log.d(TAG, "=== DASHBOARD ACTIVITY STARTED ===");

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initializeViews();
        extractFaceRecognitionData();
        setWelcomeTextFromFaceRecognition();
        loadUserData();
        setupClickListeners();
        checkFaceRegistrationStatus(); // Check if user needs face registration

        Log.d(TAG, "isFaceLogin: " + isFaceLogin + ", faceUserId: " + faceUserId);
    }

    private void initializeViews() {
        appointmentDentist = findViewById(R.id.appointmentDentist);
        welcomeText = findViewById(R.id.welcomeText);
        appointmentDate = findViewById(R.id.appointmentDate);
        appointmentTime = findViewById(R.id.appointmentTime);
        appointmentService = findViewById(R.id.appointmentService);
        appointmentStatus = findViewById(R.id.appointmentStatus);

        btnBookAppointment = findViewById(R.id.btnBookAppointment);
        btnAppointmentStatus = findViewById(R.id.btnAppointmentStatus);
        btnMedicalHistory = findViewById(R.id.btnMedicalHistory);
        btnServices = findViewById(R.id.btnServices);
        btnAboutUs = findViewById(R.id.btnAboutUs);
        btnMakePayment = findViewById(R.id.btnMakePayment);
        btnTerms = findViewById(R.id.btnTerms);
        btnLogout = findViewById(R.id.btnLogout);
        btnFaceRegistration = findViewById(R.id.btnFaceRegistration);
    }

    private void extractFaceRecognitionData() {
        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            faceUserId = extras.getString("userId");
            faceUserName = extras.getString("userName");
            faceUserEmail = extras.getString("userEmail");
            isFaceLogin = "face".equals(extras.getString("loginMethod"));

            Log.d(TAG, "Received FaceLogin Data -> ID: " + faceUserId + ", Name: " + faceUserName);
        }
    }

    private void setWelcomeTextFromFaceRecognition() {
        if (faceUserName != null && !faceUserName.isEmpty()) {
            welcomeText.setText("Welcome, " + faceUserName + "!");
        } else {
            welcomeText.setText("Welcome!");
        }
    }

    private void loadUserData() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {
            loadUserDataFromFirestore(currentUser.getUid());
            loadNextAppointment(currentUser.getUid());
        } else if (isFaceLogin && faceUserId != null) {
            loadUserDataFromFirestore(faceUserId);
            loadNextAppointment(faceUserId);
        } else {
            welcomeText.setText("Welcome! Please log in.");
            showNoUpcomingAppointments();
        }
    }

    private void loadUserDataFromFirestore(String userId) {
        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String name = document.getString("name");
                        if (name != null && !name.isEmpty()) {
                            welcomeText.setText("Welcome, " + name + "!");
                        }
                    }
                });
    }

    private void loadNextAppointment(String userId) {
        String today = getTodayDate();

        db.collection("appointments")
                .whereEqualTo("userId", userId)
                .whereGreaterThanOrEqualTo("date", today)
                .orderBy("date", Query.Direction.ASCENDING)
                .orderBy("time", Query.Direction.ASCENDING)
                .limit(1)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        DocumentSnapshot doc = query.getDocuments().get(0);
                        updateNextAppointmentCard(doc);
                    } else {
                        showNoUpcomingAppointments();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading next appointment: ", e);
                    showNoUpcomingAppointments();
                });

        Log.d(TAG, "Querying appointments for userId: " + userId);
    }

    private void updateNextAppointmentCard(DocumentSnapshot doc) {
        try {
            String service = doc.getString("service");
            String date = doc.getString("date");
            String time = doc.getString("time");
            String status = doc.getString("status");
            String dentist = doc.getString("dentist");

            Log.d(TAG, "Next appointment details - Service: " + service + ", Date: " + date + ", Time: " + time + ", Status: " + status + ", Dentist: " + dentist);

            // Format date for better readability
            String formattedDate = formatDate(date);

            if (appointmentDate != null)
                appointmentDate.setText(formattedDate != null ? formattedDate : "No date set");

            if (appointmentTime != null)
                appointmentTime.setText(time != null ? time : "No time set");

            if (appointmentService != null)
                appointmentService.setText(service != null ? service : "No service specified");

            if (appointmentDentist != null)
                appointmentDentist.setText(dentist != null ? "Dentist: " + dentist : "Dentist: Not assigned");

            if (appointmentStatus != null) {
                String displayStatus = status != null ? status : "Pending";
                appointmentStatus.setText(displayStatus);
                appointmentStatus.setVisibility(View.VISIBLE);
            }

            Log.d(TAG, "Next appointment card updated successfully");

        } catch (Exception e) {
            Log.e(TAG, "Error updating appointment card: ", e);
            showNoUpcomingAppointments();
        }
    }

    private void showNoUpcomingAppointments() {
        appointmentDate.setText("No upcoming");
        appointmentTime.setText("appointments");
        appointmentService.setText("--");
        if (appointmentStatus != null) {
            appointmentStatus.setVisibility(View.GONE);
        }
    }

    private String getTodayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    private String formatDate(String date) {
        try {
            SimpleDateFormat input = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat output = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            return output.format(input.parse(date));
        } catch (Exception e) {
            return date;
        }
    }

    private void setupClickListeners() {
        btnBookAppointment.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, BookAppointment.class);

            // 👇 Preserve face login session
            if (isFaceLogin) {
                intent.putExtra("userId", faceUserId);
                intent.putExtra("userName", faceUserName);
                intent.putExtra("userEmail", faceUserEmail);
                intent.putExtra("loginMethod", "face");
            }

            startActivity(intent);
        });

        btnAppointmentStatus.setOnClickListener(v -> {
            Toast.makeText(this, "Refreshing appointment status...", Toast.LENGTH_SHORT).show();
            if (mAuth.getCurrentUser() != null) {
                loadNextAppointment(mAuth.getCurrentUser().getUid());
            } else if (isFaceLogin && faceUserId != null) {
                loadNextAppointment(faceUserId);
            } else {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            }
        });

        btnMedicalHistory.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, ViewMedicalHistory.class);

            // 👇 Preserve face login session
            if (isFaceLogin) {
                intent.putExtra("userId", faceUserId);
                intent.putExtra("userName", faceUserName);
                intent.putExtra("userEmail", faceUserEmail);
                intent.putExtra("loginMethod", "face");
            }

            startActivity(intent);
        });

        btnServices.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, ServicesActivity.class);
            startActivity(intent);
        });

        btnAboutUs.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, AboutUs.class);
            startActivity(intent);
        });

        btnMakePayment.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, PaymentActivity.class);
            startActivity(intent);
        });

        btnFaceRegistration.setOnClickListener(v -> {
            startFaceRegistration();
        });

        btnTerms.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, Terms.class);
            startActivity(intent);
        });

        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
            Intent i = new Intent(DashboardActivity.this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
        });
    }

    private void checkFaceRegistrationStatus() {
        String currentUserId = getCurrentUserId();
        if (currentUserId != null) {
            db.collection("users")
                    .document(currentUserId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String faceData = documentSnapshot.getString("faceData");
                            // Update button text based on registration status
                            if (faceData == null || faceData.isEmpty()) {
                                btnFaceRegistration.setText("REGISTER FACE");
                                // Show prompt for new users
                                showFaceRegistrationPrompt();
                            } else {
                                btnFaceRegistration.setText("UPDATE FACE");
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error checking face registration status: ", e);
                    });
        }
    }

    private void showFaceRegistrationPrompt() {
        // Only show prompt once
        boolean alreadyPrompted = getSharedPreferences("app_prefs", MODE_PRIVATE)
                .getBoolean("face_reg_prompt_shown", false);

        if (!alreadyPrompted) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Face Registration Available")
                    .setMessage("Would you like to register your face for faster login? You can do this anytime from the dashboard.")
                    .setPositiveButton("Register Now", (dialog, which) -> {
                        startFaceRegistration();
                    })
                    .setNegativeButton("Later", null)
                    .setOnDismissListener(dialog -> {
                        // Mark as prompted
                        getSharedPreferences("app_prefs", MODE_PRIVATE)
                                .edit()
                                .putBoolean("face_reg_prompt_shown", true)
                                .apply();
                    })
                    .show();
        }
    }

    private void startFaceRegistration() {
        String currentUserId = getCurrentUserId();
        if (currentUserId != null) {
            Intent intent = new Intent(DashboardActivity.this, FaceRegistrationActivity.class);
            intent.putExtra("userId", currentUserId);
            intent.putExtra("fromDashboard", true);

            // Get user name for display
            if (faceUserName != null && !faceUserName.isEmpty()) {
                intent.putExtra("userName", faceUserName);
            } else {
                // Fallback to Firestore data
                db.collection("users")
                        .document(currentUserId)
                        .get()
                        .addOnSuccessListener(documentSnapshot -> {
                            if (documentSnapshot.exists()) {
                                String name = documentSnapshot.getString("name");
                                if (name != null) {
                                    intent.putExtra("userName", name);
                                }
                            }
                            startActivity(intent);
                        });
                return;
            }
            startActivity(intent);
        } else {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
        }
    }

    private String getCurrentUserId() {
        if (mAuth.getCurrentUser() != null) {
            return mAuth.getCurrentUser().getUid();
        } else if (isFaceLogin && faceUserId != null) {
            return faceUserId;
        }
        return null;
    }

    @Override
    protected void onResume() {
        super.onResume();

        // 🔁 Refresh data and reapply face login info if available
        if (getIntent() != null && getIntent().hasExtra("userId")) {
            faceUserId = getIntent().getStringExtra("userId");
            faceUserName = getIntent().getStringExtra("userName");
            faceUserEmail = getIntent().getStringExtra("userEmail");
            isFaceLogin = "face".equals(getIntent().getStringExtra("loginMethod"));
        }

        loadUserData();
        checkFaceRegistrationStatus(); // Refresh face registration status
    }
}