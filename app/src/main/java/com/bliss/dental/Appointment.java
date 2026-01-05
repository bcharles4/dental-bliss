package com.bliss.dental;
public class Appointment {
    private String appointmentId;
    private String userId;
    private String patientName;
    private String patientPhone;
    private String patientEmail;
    private String service;
    private String dentist;
    private String date;
    private String time;
    private String notes;
    private String status;
    private long createdAt;
    private long updatedAt;

    private String phone;


    // Default constructor required for Firestore
    public Appointment() {}

    public Appointment(String appointmentId,
                       String userId,
                       String patientName,
                       String patientPhone,
                       String patientEmail,
                       String service,
                       String dentist,
                       String date,
                       String time,
                       String notes,
                       String status) {

        this.appointmentId = appointmentId;
        this.userId = userId;
        this.patientName = patientName;
        this.patientPhone = patientPhone;   // ✅ stored but not shown in UI
        this.patientEmail = patientEmail;
        this.service = service;
        this.dentist = dentist;
        this.date = date;
        this.time = time;
        this.notes = notes;
        this.status = status;

        long now = System.currentTimeMillis();
        this.createdAt = now;
        this.updatedAt = now;
    }


    // Getters and Setters
    public String getAppointmentId() { return appointmentId; }
    public void setAppointmentId(String appointmentId) { this.appointmentId = appointmentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getPatientPhone() { return patientPhone; }
    public void setPatientPhone(String patientPhone) { this.patientPhone = patientPhone; }

    public String getPatientEmail() { return patientEmail; }
    public void setPatientEmail(String patientEmail) { this.patientEmail = patientEmail; }

    public String getService() { return service; }
    public void setService(String service) { this.service = service; }

    public String getDentist() { return dentist; }
    public void setDentist(String dentist) { this.dentist = dentist; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }


}