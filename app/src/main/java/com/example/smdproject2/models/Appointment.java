package com.example.smdproject2.models;

import com.google.firebase.Timestamp;

public class Appointment {
    private String appointmentId;
    private String patientId; // Renamed from userId for clarity
    private String patientName;
    private String doctorId;
    private String doctorName;
    private String doctorSpecialty;
    private String date;
    private String time;
    private String status; // "pending" | "accepted" | "rejected" | "skipped" | "completed"
    private double consultationFee;
    private String chatId;
    private boolean patientJoined;
    private boolean doctorJoined;
    private Timestamp callStartTime;
    private Timestamp callEndTime;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private String userId; // Keep for backward compatibility
    private String meetingId; // VideoSDK meeting room ID

    public Appointment() {
        // Default constructor required for Firestore
    }

    public Appointment(String appointmentId, String userId, String doctorId, String doctorName, String doctorSpecialty, String date, String time, String status) {
        this.appointmentId = appointmentId;
        this.userId = userId;
        this.patientId = userId; // Set both for backward compatibility
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.doctorSpecialty = doctorSpecialty;
        this.date = date;
        this.time = time;
        this.status = status;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getDoctorSpecialty() {
        return doctorSpecialty;
    }

    public void setDoctorSpecialty(String doctorSpecialty) {
        this.doctorSpecialty = doctorSpecialty;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPatientId() {
        return patientId != null ? patientId : userId; // Fallback to userId for backward compatibility
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
        this.userId = patientId; // Keep userId in sync for backward compatibility
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(double consultationFee) {
        this.consultationFee = consultationFee;
    }

    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public boolean isPatientJoined() {
        return patientJoined;
    }

    public void setPatientJoined(boolean patientJoined) {
        this.patientJoined = patientJoined;
    }

    public boolean isDoctorJoined() {
        return doctorJoined;
    }

    public void setDoctorJoined(boolean doctorJoined) {
        this.doctorJoined = doctorJoined;
    }

    public Timestamp getCallStartTime() {
        return callStartTime;
    }

    public void setCallStartTime(Timestamp callStartTime) {
        this.callStartTime = callStartTime;
    }

    public Timestamp getCallEndTime() {
        return callEndTime;
    }

    public void setCallEndTime(Timestamp callEndTime) {
        this.callEndTime = callEndTime;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getMeetingId() {
        return meetingId;
    }

    public void setMeetingId(String meetingId) {
        this.meetingId = meetingId;
    }
}


