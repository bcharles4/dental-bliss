package com.bliss.dental;
import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashMap;
import java.util.Map;

public class FirebaseAuthManager {
    private static final String TAG = "FirebaseAuthManager";
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    public FirebaseAuthManager() {
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
    }

    public Task<AuthResult> registerUser(String email, String password) {
        Log.d(TAG, "Registering user: " + email);
        return firebaseAuth.createUserWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> loginUser(String email, String password) {
        Log.d(TAG, "Logging in user: " + email);
        return firebaseAuth.signInWithEmailAndPassword(email, password);
    }

    public Task<Void> saveUserData(User user) {
        Log.d(TAG, "Saving user data for: " + user.getUserId());

        Map<String, Object> userData = new HashMap<>();
        userData.put("userId", user.getUserId());
        userData.put("name", user.getName());
        userData.put("email", user.getEmail());
        userData.put("phone", user.getPhone());
        userData.put("faceRegistered", user.isFaceRegistered());
        userData.put("faceData", user.getFaceData());
        userData.put("createdAt", FieldValue.serverTimestamp());
        userData.put("lastLogin", FieldValue.serverTimestamp());

        Log.d(TAG, "User data to save: " + userData);

        return firestore.collection("users")
                .document(user.getUserId())
                .set(userData);
    }

    public Task<DocumentSnapshot> getUserData(String userId) {
        Log.d(TAG, "Getting user data for: " + userId);
        return firestore.collection("users")
                .document(userId)
                .get();
    }

    public Task<Void> updateFaceData(String userId, String faceData) {
        Log.d(TAG, "Updating face data for user: " + userId);

        Map<String, Object> updates = new HashMap<>();
        updates.put("faceData", faceData);
        updates.put("faceRegistered", true);
        updates.put("lastLogin", FieldValue.serverTimestamp());

        Log.d(TAG, "Face data updates: " + updates);

        return firestore.collection("users")
                .document(userId)
                .update(updates);
    }

    public Task<Void> resetPassword(String email) {
        Log.d(TAG, "Resetting password for: " + email);
        return firebaseAuth.sendPasswordResetEmail(email);
    }

    public Task<QuerySnapshot> getAllUsers() {
        Log.d(TAG, "Getting all users");
        return firestore.collection("users").get();
    }

    // UPDATED: Single saveAppointment method with new field names
    public Task<Void> saveAppointment(Appointment appointment) {
        Log.d(TAG, "Saving appointment for user: " + appointment.getUserId());

        Map<String, Object> appointmentData = new HashMap<>();
        appointmentData.put("appointmentId", appointment.getAppointmentId());
        appointmentData.put("userId", appointment.getUserId());
        appointmentData.put("patientName", appointment.getPatientName());
        appointmentData.put("patientPhone", appointment.getPatientPhone());
        appointmentData.put("patientEmail", appointment.getPatientEmail());
        appointmentData.put("service", appointment.getService());
        appointmentData.put("dentist", appointment.getDentist());
        appointmentData.put("date", appointment.getDate());
        appointmentData.put("time", appointment.getTime());
        appointmentData.put("notes", appointment.getNotes());
        appointmentData.put("status", appointment.getStatus());
        appointmentData.put("createdAt", FieldValue.serverTimestamp());
        appointmentData.put("updatedAt", FieldValue.serverTimestamp());

        Log.d(TAG, "Appointment data to save: " + appointmentData);

        return firestore.collection("appointments")
                .document(appointment.getAppointmentId())
                .set(appointmentData);
    }

    // UPDATED: Single getUserAppointments method with ordering
    public Task<QuerySnapshot> getUserAppointments(String userId) {
        Log.d(TAG, "Getting appointments for user: " + userId);
        return firestore.collection("appointments")
                .whereEqualTo("userId", userId)
                .orderBy("date", Query.Direction.DESCENDING)
                .orderBy("time", Query.Direction.DESCENDING)
                .get();
    }

    public FirebaseUser getCurrentUser() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        Log.d(TAG, "Current user: " + (user != null ? user.getEmail() : "null"));
        return user;
    }

    public void signOut() {
        Log.d(TAG, "Signing out user");
        firebaseAuth.signOut();
    }
}