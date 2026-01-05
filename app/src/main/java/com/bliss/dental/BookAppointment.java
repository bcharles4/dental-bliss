package com.bliss.dental;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;


import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class BookAppointment extends AppCompatActivity implements CalendarDayAdapter.OnDayClickListener {

    private static final String TAG = "BookAppointment";

    private EditText etTime, etNotes;
    private Spinner spinnerService, spinnerDentist;
    private Button btnConfirm, btnCancel;
    private MaterialCardView calendarCard;
    private RecyclerView calendarRecyclerView;

    private TextView tvMonthYear;
    private Button btnPrevMonth, btnNextMonth;

    private FirebaseAuthManager authManager;
    private FirebaseUser currentUser;
    private FirebaseFirestore db;

    private String faceUserId, faceUserName, faceUserEmail;
    private boolean isFaceLogin = false;

    private Calendar currentMonth;
    private CalendarDay selectedDay;
    private CalendarDayAdapter calendarDayAdapter;
    private List<CalendarDay> calendarDays = new ArrayList<>();
    private Map<String, List<String>> availableSlots = new HashMap<>();
    private Map<String, Integer> appointmentCounts = new HashMap<>();
    private String userPhone = "";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_appointment);

        authManager = new FirebaseAuthManager();
        currentUser = authManager.getCurrentUser();
        db = FirebaseFirestore.getInstance();

        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            faceUserId = extras.getString("userId");
            faceUserName = extras.getString("userName");
            faceUserEmail = extras.getString("userEmail");
            isFaceLogin = "face".equals(extras.getString("loginMethod"));

            Log.d(TAG, "Face login -> ID: " + faceUserId + ", Name: " + faceUserName + ", Email: " + faceUserEmail);
        }

        if (currentUser != null) {
            loadUserPhone(currentUser.getUid());
        } else if (isFaceLogin && faceUserId != null) {
            loadUserPhone(faceUserId);
        }


        initializeViews();
        setupSpinners();
        setupCalendar();
        setupTimePicker();
        setupButtons();
        loadExistingAppointments();
    }

    private void loadUserPhone(String userId) {
        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        userPhone = documentSnapshot.getString("phone");
                        Log.d(TAG, "User phone loaded: " + userPhone);
                    }
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "Failed to load phone number", e)
                );
    }


    private void initializeViews() {
        etTime = findViewById(R.id.etTime);
        etNotes = findViewById(R.id.etNotes);
        spinnerService = findViewById(R.id.spinnerService);
        spinnerDentist = findViewById(R.id.spinnerDentist);
        btnConfirm = findViewById(R.id.btnConfirm);
        btnCancel = findViewById(R.id.btnCancel);

        calendarCard = findViewById(R.id.calendarCard);
        calendarRecyclerView = findViewById(R.id.calendarRecyclerView);
        tvMonthYear = findViewById(R.id.tvMonthYear);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);
    }

    private void setupSpinners() {
        String[] services = {"Teeth Cleaning", "Tooth Extraction", "Root Canal", "Dental Checkup", "Braces", "Adjust"};
        String[] dentists = {"Dra. Villaflor","Dr. Smith", "Dr. Cruz", "Dr. Lee", "Dr. Santos"};

        ArrayAdapter<String> serviceAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, services);
        serviceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerService.setAdapter(serviceAdapter);

        ArrayAdapter<String> dentistAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, dentists);
        dentistAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDentist.setAdapter(dentistAdapter);
    }

    private void setupCalendar() {
        currentMonth = Calendar.getInstance();
        currentMonth.set(Calendar.DAY_OF_MONTH, 1); // Start from first day of month

        // Initialize with today as selected day
        Calendar today = Calendar.getInstance();
        selectedDay = new CalendarDay(today);

        calendarRecyclerView.setLayoutManager(new GridLayoutManager(this, 7));
        calendarDayAdapter = new CalendarDayAdapter(calendarDays, this);
        calendarRecyclerView.setAdapter(calendarDayAdapter);

        generateCalendarDays();
        updateMonthHeader();

        btnPrevMonth.setOnClickListener(v -> {
            currentMonth.add(Calendar.MONTH, -1);
            updateCalendar();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentMonth.add(Calendar.MONTH, 1);
            updateCalendar();
        });
    }

    private void generateCalendarDays() {
        calendarDays.clear();

        // Get the first day of the month and its day of week
        Calendar firstDay = (Calendar) currentMonth.clone();
        firstDay.set(Calendar.DAY_OF_MONTH, 1);
        int firstDayOfWeek = firstDay.get(Calendar.DAY_OF_WEEK);

        // Add empty days for padding before the first day
        Calendar temp = (Calendar) firstDay.clone();
        temp.add(Calendar.DAY_OF_MONTH, - (firstDayOfWeek - 1));
        for (int i = 1; i < firstDayOfWeek; i++) {
            calendarDays.add(new CalendarDay(temp, true));
            temp.add(Calendar.DAY_OF_MONTH, 1);
        }

        // Add all days of the current month
        int daysInMonth = currentMonth.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int i = 1; i <= daysInMonth; i++) {
            Calendar day = (Calendar) currentMonth.clone();
            day.set(Calendar.DAY_OF_MONTH, i);
            calendarDays.add(new CalendarDay(day, false));
        }

        // Add empty days for padding after the last day (to complete 6 weeks)
        int totalCells = 42; // 6 weeks * 7 days
        int remainingCells = totalCells - calendarDays.size();
        Calendar lastDay = (Calendar) currentMonth.clone();
        lastDay.set(Calendar.DAY_OF_MONTH, daysInMonth);
        lastDay.add(Calendar.DAY_OF_MONTH, 1);

        for (int i = 0; i < remainingCells; i++) {
            calendarDays.add(new CalendarDay(lastDay, true));
            lastDay.add(Calendar.DAY_OF_MONTH, 1);
        }

        calendarDayAdapter.updateDays(calendarDays);
        Log.d(TAG, "Generated " + calendarDays.size() + " calendar days");
    }

    private void updateCalendar() {
        generateCalendarDays();
        updateMonthHeader();
        loadExistingAppointments(); // Reload appointments when month changes
    }

    private void updateMonthHeader() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        tvMonthYear.setText(sdf.format(currentMonth.getTime()));
    }

    private void setupTimePicker() {
        etTime.setOnClickListener(v -> showTimePicker());
    }

    private void showTimePicker() {
        if (selectedDay == null) {
            Toast.makeText(this, "Please select a date first", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedDay.isPast()) {
            Toast.makeText(this, "Cannot select past dates", Toast.LENGTH_SHORT).show();
            return;
        }

        String dateStr = selectedDay.getFormattedDate();
        List<String> availableTimeSlots = availableSlots.get(dateStr);

        if (availableTimeSlots == null || availableTimeSlots.isEmpty()) {
            Toast.makeText(this, "No available slots for selected date", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "No available slots for date: " + dateStr);
            return;
        }

        // Log available slots for debugging
        Log.d(TAG, "Available slots for " + dateStr + ": " + availableTimeSlots);

        final Calendar calendar = Calendar.getInstance();

        // Set initial time to first available slot or current time
        if (selectedDay.isToday()) {
            // For today, set to current time or next available slot
            calendar.setTime(new Date());
        } else {
            // For future dates, set to first available slot (8:00 AM)
            calendar.set(Calendar.HOUR_OF_DAY, 8);
            calendar.set(Calendar.MINUTE, 0);
        }

        TimePickerDialog timePicker = new TimePickerDialog(this,
                (TimePicker view, int hourOfDay, int minute) -> {
                    String selectedTime24 = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);

                    Log.d(TAG, "User selected time - 24h: " + selectedTime24 +
                            " for date: " + dateStr);

                    // Check if the slot is available
                    if (isSlotAvailable(dateStr, selectedTime24)) {
                        String displayTime = convertTo12HourTime(selectedTime24);
                        etTime.setText(displayTime);
                        Log.d(TAG, "Time slot selected successfully: " + displayTime);
                        Toast.makeText(BookAppointment.this, "Time selected: " + displayTime, Toast.LENGTH_SHORT).show();
                    } else {
                        Log.d(TAG, "Time slot NOT available: " + selectedTime24);
                        Toast.makeText(BookAppointment.this,
                                "This time slot is not available. Please choose another time between 8:00 AM - 5:00 PM",
                                Toast.LENGTH_LONG).show();
                    }
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                false); // 24-hour format

        timePicker.setTitle("Select Time for " + dateStr + " (8:00 AM - 5:00 PM)");
        timePicker.show();
    }

    private boolean isSlotAvailable(String date, String time) {
        List<String> slots = availableSlots.get(date);
        boolean isAvailable = slots != null && slots.contains(time);

        Log.d(TAG, "Slot availability check - Date: " + date +
                ", Time: " + time + ", Available: " + isAvailable);

        if (slots != null) {
            Log.d(TAG, "All available slots for " + date + ": " + slots);
        }

        return isAvailable;
    }

    private void loadExistingAppointments() {
        String monthKey = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(currentMonth.getTime());

        Log.d(TAG, "Loading appointments for month: " + monthKey);

        db.collection("appointments")
                .whereGreaterThanOrEqualTo("date", monthKey + "-01")
                .whereLessThanOrEqualTo("date", monthKey + "-31")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    appointmentCounts.clear();
                    availableSlots.clear();

                    Log.d(TAG, "Found " + queryDocumentSnapshots.size() + " appointments");

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String date = document.getString("date");
                        String time = document.getString("time");

                        Log.d(TAG, "Appointment found - Date: " + date + ", Time: " + time);

                        // Count appointments per date
                        int count = appointmentCounts.getOrDefault(date, 0);
                        appointmentCounts.put(date, count + 1);

                        // Store booked slots
                        if (!availableSlots.containsKey(date)) {
                            availableSlots.put(date, new ArrayList<>());
                        }
                        availableSlots.get(date).add(time);
                    }

                    // Generate available slots for all dates in current month
                    generateAvailableSlots();

                    // Update adapter with new appointment data
                    calendarDayAdapter.updateAppointmentData(appointmentCounts, availableSlots);

                    Log.d(TAG, "Loaded " + appointmentCounts.size() + " appointment dates");
                    Log.d(TAG, "Generated available slots for " + availableSlots.size() + " dates");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading appointments: " + e.getMessage());
                    generateAvailableSlots(); // Generate default slots even if loading fails
                    calendarDayAdapter.updateAppointmentData(appointmentCounts, availableSlots);
                });
    }

    private void generateAvailableSlots() {
        // Generate available slots for all days in the current month
        int daysInMonth = currentMonth.getActualMaximum(Calendar.DAY_OF_MONTH);

        Log.d(TAG, "Generating available slots for " + daysInMonth + " days in month");

        for (int i = 1; i <= daysInMonth; i++) {
            String dateKey = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(currentMonth.getTime()) +
                    "-" + String.format(Locale.getDefault(), "%02d", i);

            List<String> generatedSlots = generateTimeSlotsForDate(dateKey);

            // If this date already has appointments in availableSlots (from Firestore),
            // remove those booked slots from the generated slots
            if (availableSlots.containsKey(dateKey)) {
                List<String> bookedSlots = availableSlots.get(dateKey);
                if (bookedSlots != null && !bookedSlots.isEmpty()) {
                    Log.d(TAG, "Removing " + bookedSlots.size() + " booked slots from " + dateKey);
                    generatedSlots.removeAll(bookedSlots);
                }
            }

            availableSlots.put(dateKey, generatedSlots);
            Log.d(TAG, "Date " + dateKey + " has " + generatedSlots.size() + " available slots");
        }
    }

    private List<String> generateTimeSlotsForDate(String date) {
        List<String> slots = new ArrayList<>();

        try {
            // Parse the date to check if it's in the past
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Calendar dateCal = Calendar.getInstance();
            dateCal.setTime(sdf.parse(date));

            // Set to beginning of the day for comparison
            dateCal.set(Calendar.HOUR_OF_DAY, 0);
            dateCal.set(Calendar.MINUTE, 0);
            dateCal.set(Calendar.SECOND, 0);
            dateCal.set(Calendar.MILLISECOND, 0);

            Calendar now = Calendar.getInstance();
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            // If date is in the past (before today), no available slots
            if (dateCal.before(today)) {
                Log.d(TAG, "Date is in the past: " + date);
                return slots;
            }

            boolean isToday = dateCal.equals(today);
            Log.d(TAG, "Generating slots for " + date + " (Today: " + isToday + ")");

            // Generate slots from 8:00 AM to 5:00 PM, every 30 minutes
            for (int hour = 8; hour <= 17; hour++) {
                for (int minute = 0; minute < 60; minute += 30) {
                    if (hour == 17 && minute > 0) break; // No slots after 5:00 PM

                    // For today, only show future time slots
                    if (isToday) {
                        Calendar slotTime = Calendar.getInstance();
                        slotTime.set(Calendar.HOUR_OF_DAY, hour);
                        slotTime.set(Calendar.MINUTE, minute);
                        slotTime.set(Calendar.SECOND, 0);

                        if (slotTime.before(now)) {
                            Log.d(TAG, "Skipping past time slot: " + hour + ":" + minute);
                            continue; // Skip past time slots for today
                        }
                    }

                    String timeSlot = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
                    slots.add(timeSlot);
                    Log.d(TAG, "Added time slot: " + timeSlot + " for " + date);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error generating time slots for date: " + date, e);
        }

        Log.d(TAG, "Generated " + slots.size() + " time slots for " + date);
        return slots;
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH) &&
                cal1.get(Calendar.DAY_OF_MONTH) == cal2.get(Calendar.DAY_OF_MONTH);
    }

    private void setupButtons() {
        btnConfirm.setOnClickListener(v -> saveAppointment());
        btnCancel.setOnClickListener(v -> {
            startActivity(new Intent(BookAppointment.this, DashboardActivity.class));
            finish();
        });
    }

    @Override
    public void onDayClick(CalendarDay day) {
        if (day.isPast() || day.isEmpty()) {
            Toast.makeText(this, "Cannot select this date", Toast.LENGTH_SHORT).show();
            return;
        }

        selectedDay = day;

        // Clear time selection when date changes
        etTime.setText("");

        String dateStr = day.getFormattedDate();
        int appointmentCount = appointmentCounts.getOrDefault(dateStr, 0);
        List<String> availableTimeSlots = availableSlots.get(dateStr);
        int availableCount = availableTimeSlots != null ? availableTimeSlots.size() : 0;

        String message;
        if (appointmentCount > 0) {
            message = dateStr + " - " + appointmentCount + " booked, " + availableCount + " slots available";
        } else {
            message = dateStr + " - " + availableCount + " slots available";
        }

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        Log.d(TAG, "Selected: " + dateStr + ", Booked: " + appointmentCount + ", Available: " + availableCount);

        // Show available slots in log
        if (availableTimeSlots != null) {
            Log.d(TAG, "Available slots: " + availableTimeSlots);
        }
    }

    private void saveAppointment() {
        if (selectedDay == null) {
            Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedDay.isPast()) {
            Toast.makeText(this, "Cannot book appointment for past dates", Toast.LENGTH_SHORT).show();
            return;
        }

        String time = etTime.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();
        String service = spinnerService.getSelectedItem().toString();
        String dentist = spinnerDentist.getSelectedItem().toString();

        if (time.isEmpty()) {
            Toast.makeText(this, "Please select time", Toast.LENGTH_SHORT).show();
            return;
        }

        String date = selectedDay.getFormattedDate();
        String time24 = convertTo24HourTime(time);

        Log.d(TAG, "Saving appointment - Date: " + date + ", Time: " + time + " (24h: " + time24 + ")");

        // Validate time slot availability
        if (!isSlotAvailable(date, time24)) {
            Toast.makeText(this, "Selected time slot is no longer available. Please select another time.", Toast.LENGTH_LONG).show();
            return;
        }

        String userId, userName, userEmail;
        if (currentUser != null) {
            userId = currentUser.getUid();
            userEmail = currentUser.getEmail();
            userName = (currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty())
                    ? currentUser.getDisplayName()
                    : extractNameFromEmail(userEmail);
        } else if (isFaceLogin && faceUserId != null) {
            userId = faceUserId;
            userName = (faceUserName != null && !faceUserName.isEmpty()) ? faceUserName : "Patient";
            userEmail = faceUserEmail != null ? faceUserEmail : "unknown@faceuser.com";
        } else {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String appointmentId = UUID.randomUUID().toString();
        Appointment appointment = new Appointment(
                appointmentId,
                userId,
                userName,
                userPhone,   // ✅ phone included but hidden
                userEmail,
                service,
                dentist,
                date,
                time24,
                notes,
                "Pending"
        );


        Log.d(TAG, "Saving appointment: " + appointment);

        authManager.saveAppointment(appointment)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Appointment booked successfully!", Toast.LENGTH_SHORT).show();
                    loadExistingAppointments(); // Refresh calendar data

                    Intent intent = new Intent(BookAppointment.this, DashboardActivity.class);
                    if (isFaceLogin) {
                        intent.putExtra("userId", faceUserId);
                        intent.putExtra("userName", faceUserName);
                        intent.putExtra("userEmail", faceUserEmail);
                        intent.putExtra("loginMethod", "face");
                    }
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to book appointment: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Appointment booking failed", e);
                });
    }

    private String convertTo24HourTime(String time12Hour) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
            Date date = inputFormat.parse(time12Hour);
            return outputFormat.format(date);
        } catch (Exception e) {
            Log.e(TAG, "Error converting time to 24-hour format: " + time12Hour, e);
            // If parsing fails, try to extract time directly
            if (time12Hour.matches(".*[aApP][mM].*")) {
                // It's in 12-hour format but parsing failed, try manual conversion
                return manuallyConvertTo24Hour(time12Hour);
            }
            return time12Hour; // Return original if conversion fails
        }
    }

    private String manuallyConvertTo24Hour(String time12Hour) {
        try {
            String[] parts = time12Hour.split(":");
            int hour = Integer.parseInt(parts[0]);
            String minutePart = parts[1];
            String[] minuteAndAmPm = minutePart.split(" ");
            int minute = Integer.parseInt(minuteAndAmPm[0]);
            String amPm = minuteAndAmPm[1].toLowerCase();

            if (amPm.equals("pm") && hour != 12) {
                hour += 12;
            } else if (amPm.equals("am") && hour == 12) {
                hour = 0;
            }

            return String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
        } catch (Exception e) {
            Log.e(TAG, "Manual time conversion failed: " + time12Hour, e);
            return time12Hour;
        }
    }

    private String convertTo12HourTime(String time24) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            Date date = inputFormat.parse(time24);
            return outputFormat.format(date);
        } catch (Exception e) {
            Log.e(TAG, "Error converting time to 12-hour format: " + time24, e);
            return time24;
        }
    }

    private String extractNameFromEmail(String email) {
        if (email == null) return "Patient";
        String namePart = email.split("@")[0];
        return namePart.substring(0, 1).toUpperCase() + namePart.substring(1);
    }
}