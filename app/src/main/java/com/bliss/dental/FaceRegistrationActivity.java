package com.bliss.dental;
import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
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
import com.google.mlkit.vision.face.Face;

import java.nio.ByteBuffer;

public class FaceRegistrationActivity extends AppCompatActivity {
    private PreviewView cameraPreview;
    private ImageView capturedImage;
    private Button captureButton, retakeButton, confirmButton, skipButton;
    private ProgressBar progressBar;
    private TextView statusText, instructionText;

    private ProcessCameraProvider cameraProvider;
    private ImageCapture imageCapture;
    private Bitmap capturedBitmap;

    private FaceRecognitionManager faceRecognitionManager;
    private FirebaseAuthManager authManager;
    private String userId;

    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_registration);

        initializeViews();
        faceRecognitionManager = new FaceRecognitionManager();
        authManager = new FirebaseAuthManager();

        userId = getIntent().getStringExtra("userId");
        if (userId == null) {
            Toast.makeText(this, "User ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupClickListeners();
        checkCameraPermission();
    }

    private void initializeViews() {
        cameraPreview = findViewById(R.id.cameraPreview);
        capturedImage = findViewById(R.id.capturedImage);
        captureButton = findViewById(R.id.captureButton);
        retakeButton = findViewById(R.id.retakeButton);
        confirmButton = findViewById(R.id.confirmButton);
        skipButton = findViewById(R.id.skipButton);
        progressBar = findViewById(R.id.progressBar);
        statusText = findViewById(R.id.statusText);
        instructionText = findViewById(R.id.instructionText);
    }

    private void setupClickListeners() {
        captureButton.setOnClickListener(v -> captureImage());
        retakeButton.setOnClickListener(v -> retakeImage());
        confirmButton.setOnClickListener(v -> confirmFaceRegistration());
        skipButton.setOnClickListener(v -> skipFaceRegistration());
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
                Toast.makeText(this, "Camera permission is required for face registration", Toast.LENGTH_LONG).show();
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
                Toast.makeText(this, "Camera initialization failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, "Failed to start camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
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
                        Toast.makeText(FaceRegistrationActivity.this,
                                "Capture failed: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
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
        statusText.setText("Analyzing your face...");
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
                        Toast.makeText(this, "Multiple faces detected. Capture only your face.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Face face = faces.get(0);
                    if (Math.abs(face.getHeadEulerAngleY()) > 10 || Math.abs(face.getHeadEulerAngleZ()) > 10) {
                        Toast.makeText(this, "Please look straight at the camera.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    showCapturedImage();
                    Toast.makeText(this, "Face detected successfully!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    statusText.setVisibility(View.GONE);
                    captureButton.setEnabled(true);
                    Toast.makeText(this, "Face detection failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }


    private void showCapturedImage() {
        cameraPreview.setVisibility(View.GONE);
        capturedImage.setVisibility(View.VISIBLE);
        capturedImage.setImageBitmap(capturedBitmap);

        captureButton.setVisibility(View.GONE);
        retakeButton.setVisibility(View.VISIBLE);
        confirmButton.setVisibility(View.VISIBLE);
        instructionText.setText("Face detected! Confirm to register or retake.");
    }

    private void retakeImage() {
        cameraPreview.setVisibility(View.VISIBLE);
        capturedImage.setVisibility(View.GONE);

        captureButton.setVisibility(View.VISIBLE);
        retakeButton.setVisibility(View.GONE);
        confirmButton.setVisibility(View.GONE);
        instructionText.setText("Position your face in the frame and ensure good lighting");

        capturedBitmap = null;
    }

    private void confirmFaceRegistration() {
        if (capturedBitmap == null) return;

        progressBar.setVisibility(View.VISIBLE);
        statusText.setVisibility(View.VISIBLE);
        statusText.setText("Registering face...");
        confirmButton.setEnabled(false);

        faceRecognitionManager.detectFaces(capturedBitmap)
                .addOnSuccessListener(faces -> {
                    if (faces.isEmpty()) {
                        progressBar.setVisibility(View.GONE);
                        statusText.setVisibility(View.GONE);
                        confirmButton.setEnabled(true);
                        Toast.makeText(this, "No face detected", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        Face face = faces.get(0);
                        float[] embeddings = faceRecognitionManager.generateFaceEmbeddings(face);
                        String faceData = faceRecognitionManager.embeddingsToString(embeddings);

                        // Save face data to Firebase
                        authManager.updateFaceData(userId, faceData)
                                .addOnCompleteListener(task -> {
                                    progressBar.setVisibility(View.GONE);
                                    statusText.setVisibility(View.GONE);
                                    confirmButton.setEnabled(true);

                                    if (task.isSuccessful()) {
                                        Toast.makeText(this, "Face registered successfully!", Toast.LENGTH_SHORT).show();
                                        navigateToDashboard();
                                    } else {
                                        Toast.makeText(this,
                                                "Failed to register face: " + task.getException().getMessage(),
                                                Toast.LENGTH_SHORT).show();
                                    }
                                });
                    } catch (Exception e) {
                        progressBar.setVisibility(View.GONE);
                        statusText.setVisibility(View.GONE);
                        confirmButton.setEnabled(true);
                        Toast.makeText(this, "Face processing error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    statusText.setVisibility(View.GONE);
                    confirmButton.setEnabled(true);
                    Toast.makeText(this, "Face processing failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void skipFaceRegistration() {
        new AlertDialog.Builder(this)
                .setTitle("Skip Face Registration")
                .setMessage("You can register your face later for faster login. Continue without face registration?")
                .setPositiveButton("Yes", (dialog, which) -> navigateToDashboard())
                .setNegativeButton("No", null)
                .show();
    }

    private void navigateToDashboard() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
    }
}