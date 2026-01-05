package com.bliss.dental;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bliss.dental.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

public class ViewMedicalHistory extends AppCompatActivity {

    private static final String TAG = "ViewMedicalHistory";

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private LinearLayout historyContainer;

    private String faceUserId;
    private boolean isFaceLogin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_medical_history);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        historyContainer = findViewById(R.id.historyContainer);

        findViewById(R.id.btnBack).setOnClickListener(view -> finish());

        if (getIntent().hasExtra("loginMethod") && "face".equals(getIntent().getStringExtra("loginMethod"))) {
            isFaceLogin = true;
            faceUserId = getIntent().getStringExtra("userId");
        }

        loadConfirmedAppointments();
    }

    private void loadConfirmedAppointments() {
        String userId;
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {
            userId = currentUser.getUid();
        } else if (isFaceLogin && faceUserId != null) {
            userId = faceUserId;
        } else {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("appointments")
                .whereEqualTo("userId", userId)
                .whereEqualTo("status", "Confirmed")
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    historyContainer.removeAllViews();

                    if (querySnapshot.isEmpty()) {
                        TextView emptyText = new TextView(this);
                        emptyText.setText("No confirmed appointments found.");
                        emptyText.setPadding(16, 16, 16, 16);
                        historyContainer.addView(emptyText);
                        return;
                    }

                    LayoutInflater inflater = LayoutInflater.from(this);

                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        String service = doc.getString("service");
                        String date = doc.getString("date");
                        String time = doc.getString("time");
                        String dentist = doc.getString("dentist");
                        String notes = doc.getString("notes");

                        View cardView = inflater.inflate(R.layout.item_medical_history, historyContainer, false);

                        TextView textService = cardView.findViewById(R.id.textService);
                        TextView textDate = cardView.findViewById(R.id.textDate);
                        TextView textTime = cardView.findViewById(R.id.textTime);
                        TextView textDentist = cardView.findViewById(R.id.textDentist);
                        TextView textNotes = cardView.findViewById(R.id.textNotes);

                        textService.setText("Service: " + (service != null ? service : "N/A"));
                        textDate.setText("Date: " + (date != null ? date : "N/A"));
                        textTime.setText("Time: " + (time != null ? time : "N/A"));
                        textDentist.setText("Dentist: " + (dentist != null ? dentist : "N/A"));
                        textNotes.setText("Notes: " + (notes != null ? notes : "None"));

                        historyContainer.addView(cardView);
                    }

                    Log.d(TAG, "Loaded confirmed appointments: " + querySnapshot.size());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading confirmed appointments", e);
                    Toast.makeText(this, "Error loading history", Toast.LENGTH_SHORT).show();
                });
    }
}
