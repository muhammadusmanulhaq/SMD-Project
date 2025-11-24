package com.example.smdproject2.models;

import com.google.firebase.Timestamp;

import java.util.List;
import java.util.Map;

public class Chat {
    private String chatId;
    private List<String> participants;
    private String patientId;
    private String patientName;
    private String doctorId;
    private String doctorName;
    private String lastMessage;
    private Timestamp lastMessageTime;
    private String lastMessageSender;
    private Map<String, Integer> unreadCount;
    private boolean hasAppointment;
    private String appointmentId;
    private Timestamp createdAt;

    public Chat() {
        // Default constructor required for Firestore
    }

    public Chat(String chatId, List<String> participants, String patientId, String patientName,
                String doctorId, String doctorName, String lastMessage, Timestamp lastMessageTime,
                String lastMessageSender, Map<String, Integer> unreadCount, boolean hasAppointment,
                String appointmentId, Timestamp createdAt) {
        this.chatId = chatId;
        this.participants = participants;
        this.patientId = patientId;
        this.patientName = patientName;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.lastMessage = lastMessage;
        this.lastMessageTime = lastMessageTime;
        this.lastMessageSender = lastMessageSender;
        this.unreadCount = unreadCount;
        this.hasAppointment = hasAppointment;
        this.appointmentId = appointmentId;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public List<String> getParticipants() {
        return participants;
    }

    public void setParticipants(List<String> participants) {
        this.participants = participants;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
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

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public Timestamp getLastMessageTime() {
        return lastMessageTime;
    }

    public void setLastMessageTime(Timestamp lastMessageTime) {
        this.lastMessageTime = lastMessageTime;
    }

    public String getLastMessageSender() {
        return lastMessageSender;
    }

    public void setLastMessageSender(String lastMessageSender) {
        this.lastMessageSender = lastMessageSender;
    }

    public Map<String, Integer> getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(Map<String, Integer> unreadCount) {
        this.unreadCount = unreadCount;
    }

    public boolean isHasAppointment() {
        return hasAppointment;
    }

    public void setHasAppointment(boolean hasAppointment) {
        this.hasAppointment = hasAppointment;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}

