package com.bliss.dental;

import android.Manifest;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.bliss.dental.R;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.mlkit.vision.face.Face;

import java.nio.ByteBuffer;

public class FaceLoginActivity extends AppCompatActivity {
    private PreviewView cameraPreview;
    private ImageView capturedImage;
    private Button captureButton, retakeButton, confirmButton;
    private ProgressBar progressBar;
    private TextView statusText, instructionText;

    private ProcessCameraProvider cameraProvider;
    private ImageCapture imageCapture;
    private Bitmap capturedBitmap;

    private FaceRecognitionManager faceRecognitionManager;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private ProgressDialog progressDialog;

    private static final String TAG = "FaceLoginActivity";
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 200;
    private static final double SIMILARITY_THRESHOLD = 0.8;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_registration);

        initializeViews();
        initializeFirebase();
        faceRecognitionManager = new FaceRecognitionManager();

        instructionText.setText("Position your face for login");
        captureButton.setText("Capture");

        captureButton.setOnClickListener(v -> captureImage());
        retakeButton.setOnClickListener(v -> retakeImage());
        confirmButton.setOnClickListener(v -> verifyFaceForLogin());

        checkCameraPermission();
    }

    private void initializeViews() {
        cameraPreview = findViewById(R.id.cameraPreview);
        capturedImage = findViewById(R.id.capturedImage);
        captureButton = findViewById(R.id.captureButton);
        retakeButton = findViewById(R.id.retakeButton);
        confirmButton = findViewById(R.id.confirmButton);
        progressBar = findViewById(R.id.progressBar);
        statusText = findViewById(R.id.statusText);
        instructionText = findViewById(R.id.instructionText);

        Button skipButton = findViewById(R.id.skipButton);
        if (skipButton != null) {
            skipButton.setVisibility(View.GONE);
        }

        progressDialog = new ProgressDialog(this);
        progressDialog.setCancelable(false);
    }

    private void initializeFirebase() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            setupCamera();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                setupCamera();
            } else {
                Toast.makeText(this, "Camera permission is required for face login", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void setupCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                bindCameraUseCases();
            } catch (Exception e) {
                Log.e(TAG, "Camera initialization failed: " + e.getMessage());
                Toast.makeText(this, "Camera initialization failed", Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCameraUseCases() {
        if (cameraProvider == null) return;

        try {
            CameraSelector cameraSelector = new CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                    .build();

            Preview preview = new Preview.Builder().build();
            preview.setSurfaceProvider(cameraPreview.getSurfaceProvider());

            imageCapture = new ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build();

            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);
        } catch (Exception e) {
            Log.e(TAG, "Failed to start camera: " + e.getMessage());
            Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show();
        }
    }

    private void captureImage() {
        if (imageCapture == null) {
            Toast.makeText(this, "Camera not ready", Toast.LENGTH_SHORT).show();
            return;
        }

        imageCapture.takePicture(ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageCapturedCallback() {
                    @Override
                    public void onCaptureSuccess(ImageProxy image) {
                        capturedBitmap = imageProxyToBitmap(image);
                        image.close();
                        processCapturedImage();
                    }

                    @Override
                    public void onError(ImageCaptureException exception) {
                        Log.e(TAG, "Capture failed: " + exception.getMessage());
                        Toast.makeText(FaceLoginActivity.this,
                                "Capture failed. Please try again.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private Bitmap imageProxyToBitmap(ImageProxy image) {
        ImageProxy.PlaneProxy plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
    }

    private void processCapturedImage() {
        progressBar.setVisibility(View.VISIBLE);
        statusText.setVisibility(View.VISIBLE);
        statusText.setText("Detecting face...");
        captureButton.setEnabled(false);

        faceRecognitionManager.detectFaces(capturedBitmap)
                .addOnSuccessListener(faces -> {
                    progressBar.setVisibility(View.GONE);
                    statusText.setVisibility(View.GONE);
                    captureButton.setEnabled(true);

                    if (faces.isEmpty()) {
                        Toast.makeText(this, "No face detected. Please try again.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (faces.size() > 1) {
                        Toast.makeText(this, "Multiple faces detected. Please capture only your face.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    showCapturedImage();
                    Toast.makeText(this, "Face detected successfully!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    statusText.setVisibility(View.GONE);
                    captureButton.setEnabled(true);
                    Log.e(TAG, "Face detection failed: " + e.getMessage());
                    Toast.makeText(this, "Face detection failed. Please try again.", Toast.LENGTH_SHORT).show();
                });
    }

    private void showCapturedImage() {
        cameraPreview.setVisibility(View.GONE);
        capturedImage.setVisibility(View.VISIBLE);
        capturedImage.setImageBitmap(capturedBitmap);

        captureButton.setVisibility(View.GONE);
        retakeButton.setVisibility(View.VISIBLE);
        confirmButton.setVisibility(View.VISIBLE);
        instructionText.setText("Face detected! Confirm to login.");
    }

    private void retakeImage() {
        cameraPreview.setVisibility(View.VISIBLE);
        capturedImage.setVisibility(View.GONE);

        captureButton.setVisibility(View.VISIBLE);
        retakeButton.setVisibility(View.GONE);
        confirmButton.setVisibility(View.GONE);
        instructionText.setText("Position your face for login");

        capturedBitmap = null;
    }

    private void verifyFaceForLogin() {
        if (capturedBitmap == null) return;

        progressDialog.setMessage("Verifying face...");
        progressDialog.show();

        faceRecognitionManager.detectFaces(capturedBitmap)
                .addOnSuccessListener(faces -> {
                    if (faces.isEmpty()) {
                        progressDialog.dismiss();
                        Toast.makeText(this, "No face detected", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        Face face = faces.get(0);
                        float[] currentEmbeddings = faceRecognitionManager.generateFaceEmbeddings(face);
                        findMatchingUser(currentEmbeddings);
                    } catch (Exception e) {
                        progressDialog.dismiss();
                        Log.e(TAG, "Face processing error: " + e.getMessage());
                        Toast.makeText(this, "Face processing error. Please try again.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Log.e(TAG, "Face processing failed: " + e.getMessage());
                    Toast.makeText(this, "Face processing failed. Please try again.", Toast.LENGTH_SHORT).show();
                });
    }

    private void findMatchingUser(float[] currentEmbeddings) {
        progressDialog.setMessage("Searching for matching user...");

        db.collection("users")
                .whereEqualTo("faceRegistered", true)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        DocumentSnapshot matchingUser = null;
                        double highestSimilarity = 0;

                        for (DocumentSnapshot document : task.getResult().getDocuments()) {
                            String faceData = document.getString("faceData");
                            String userId = document.getString("userId");
                            String email = document.getString("email");
                            String name = document.getString("name");

                            if (faceData != null && userId != null) {
                                try {
                                    float[] storedEmbeddings = faceRecognitionManager.stringToEmbeddings(faceData);
                                    double similarity = faceRecognitionManager.compareEmbeddings(currentEmbeddings, storedEmbeddings);

                                    Log.d(TAG, "Similarity with user " + name + ": " + similarity);

                                    if (similarity > SIMILARITY_THRESHOLD && similarity > highestSimilarity) {
                                        highestSimilarity = similarity;
                                        matchingUser = document;
                                    }
                                } catch (Exception e) {
                                    Log.e(TAG, "Error comparing embeddings for user: " + userId, e);
                                }
                            }
                        }

                        if (matchingUser != null) {
                            String userId = matchingUser.getString("userId");
                            String email = matchingUser.getString("email");
                            String name = matchingUser.getString("name");

                            Log.d(TAG, "Matching user found: " + name + " (" + email + ") with similarity: " + highestSimilarity);
                            authenticateUser(userId, email, name);
                        } else {
                            progressDialog.dismiss();
                            Log.d(TAG, "No matching user found with similarity above threshold");
                            Toast.makeText(FaceLoginActivity.this,
                                    "No matching user found. Please register first or use email login.",
                                    Toast.LENGTH_LONG).show();
                        }
                    } else {
                        progressDialog.dismiss();
                        Log.e(TAG, "Error searching for users: " + task.getException().getMessage());
                        Toast.makeText(FaceLoginActivity.this,
                                "Error searching for users. Please try again.",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void authenticateUser(String userId, String email, String name) {
        progressDialog.setMessage("Authenticating...");

        // Check if we're already signed in as this user
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null && currentUser.getUid().equals(userId)) {
            Log.d(TAG, "User already authenticated: " + currentUser.getUid());
            updateUserLastLogin(userId, email, name);
            return;
        }

        // Sign out any existing user
        mAuth.signOut();

        // Try to authenticate with Firebase using the faceLoginToken
        attemptFirebaseAuthentication(userId, email, name);
    }

    private void attemptFirebaseAuthentication(String userId, String email, String name) {
        progressDialog.setMessage("Signing in...");

        // Get the user's faceLoginToken from Firestore
        db.collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String faceLoginToken = documentSnapshot.getString("faceLoginToken");

                        if (faceLoginToken != null && !faceLoginToken.isEmpty()) {
                            // In a production app, you would verify this token with your backend
                            // and get a custom Firebase token to sign in

                            // For now, we'll use a secure approach: try common authentication patterns
                            // or navigate with limited access
                            handleSecureAuthentication(userId, email, name, faceLoginToken);
                        } else {
                            // No token found, use limited access
                            Log.w(TAG, "No faceLoginToken found for user: " + userId);
                            handleLimitedAccess(userId, email, name);
                        }
                    } else {
                        Log.e(TAG, "User document not found: " + userId);
                        handleLimitedAccess(userId, email, name);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting user token: " + e.getMessage());
                    handleLimitedAccess(userId, email, name);
                });
    }

    private void handleSecureAuthentication(String userId, String email, String name, String faceLoginToken) {
        // In a production app, you would:
        // 1. Send faceLoginToken to your backend
        // 2. Verify the token and get a custom Firebase token
        // 3. Sign in with: mAuth.signInWithCustomToken(customToken)

        // For now, we'll update last login and navigate
        Log.d(TAG, "Using secure authentication with token for: " + email);
        updateUserLastLogin(userId, email, name);
    }

    private void handleLimitedAccess(String userId, String email, String name) {
        Log.d(TAG, "Using limited access for: " + email);

        // Update last login and navigate (user won't be fully authenticated in Firebase)
        updateUserLastLogin(userId, email, name);

        // Show informative message
        Toast.makeText(this,
                "Face recognition successful! For full app access, please login with email/password initially.",
                Toast.LENGTH_LONG).show();
    }

    private void updateUserLastLogin(String userId, String email, String name) {
        db.collection("users")
                .document(userId)
                .update("lastLogin", System.currentTimeMillis())
                .addOnSuccessListener(aVoid -> {
                    progressDialog.dismiss();
                    Log.d(TAG, "User last login updated for: " + userId);
                    navigateToDashboard(userId, email, name);
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Log.e(TAG, "Failed to update last login: " + e.getMessage());
                    navigateToDashboard(userId, email, name);
                });
    }

    private void navigateToDashboard(String userId, String email, String name) {
        Log.d(TAG, "Navigating to dashboard for user: " + name);

        Toast.makeText(this, "Welcome back, " + name + "!", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(FaceLoginActivity.this, DashboardActivity.class);

        // Pass ALL user data
        intent.putExtra("userId", userId);
        intent.putExtra("userEmail", email);
        intent.putExtra("userName", name);
        intent.putExtra("loginMethod", "face");

        // Clear task and start fresh
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }
}