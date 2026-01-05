package com.bliss.dental;
import android.graphics.Bitmap;
import android.graphics.Rect;

import com.google.android.gms.tasks.Task;
import com.google.gson.Gson;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.util.List;

public class FaceRecognitionManager {
    private FaceDetector faceDetector;
    private Gson gson;

    public FaceRecognitionManager() {
        // Configure face detector
        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                .build();

        faceDetector = FaceDetection.getClient(options);
        gson = new Gson();
    }

    // Detect faces in bitmap
    public Task<List<Face>> detectFaces(Bitmap bitmap) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        return faceDetector.process(image);
    }

    // Generate face embeddings from detected face
    public float[] generateFaceEmbeddings(Face face) {
        if (face == null) {
            return new float[0];
        }

        Rect boundingBox = face.getBoundingBox();

        // Simple feature vector based on face position and size
        // In a real app, you would use a proper face recognition model like TensorFlow Lite
        return new float[] {
                boundingBox.centerX(),
                boundingBox.centerY(),
                boundingBox.width(),
                boundingBox.height(),
                face.getHeadEulerAngleY(),
                face.getHeadEulerAngleZ()
        };
    }

    // Convert embeddings to string for storage
    public String embeddingsToString(float[] embeddings) {
        if (embeddings == null || embeddings.length == 0) {
            return "[]";
        }
        return gson.toJson(embeddings);
    }

    // Convert string back to embeddings
    public float[] stringToEmbeddings(String embeddingsString) {
        if (embeddingsString == null || embeddingsString.isEmpty()) {
            return new float[0];
        }
        try {
            return gson.fromJson(embeddingsString, float[].class);
        } catch (Exception e) {
            return new float[0];
        }
    }

    // Compare two face embeddings (cosine similarity)
    public double compareEmbeddings(float[] emb1, float[] emb2) {
        if (emb1 == null || emb2 == null || emb1.length != emb2.length) {
            return 0.0;
        }

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < emb1.length; i++) {
            dotProduct += emb1[i] * emb2[i];
            norm1 += Math.pow(emb1[i], 2);
            norm2 += Math.pow(emb2[i], 2);
        }

        if (norm1 == 0.0 || norm2 == 0.0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}