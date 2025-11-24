package com.example.smdproject2.models;

import com.google.firebase.Timestamp;

public class HealthRecord {
    private String recordId;
    private String type;
    private int systolic;
    private int diastolic;
    private int pulse;
    private String date;
    private String time;
    private Timestamp timestamp;
    private String source;

    public HealthRecord() {
        // Default constructor required for Firestore
    }

    public HealthRecord(String recordId, String type, int systolic, int diastolic, int pulse,
                       String date, String time, Timestamp timestamp, String source) {
        this.recordId = recordId;
        this.type = type;
        this.systolic = systolic;
        this.diastolic = diastolic;
        this.pulse = pulse;
        this.date = date;
        this.time = time;
        this.timestamp = timestamp;
        this.source = source;
    }

    // Getters and Setters
    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getSystolic() {
        return systolic;
    }

    public void setSystolic(int systolic) {
        this.systolic = systolic;
    }

    public int getDiastolic() {
        return diastolic;
    }

    public void setDiastolic(int diastolic) {
        this.diastolic = diastolic;
    }

    public int getPulse() {
        return pulse;
    }

    public void setPulse(int pulse) {
        this.pulse = pulse;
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

    public Timestamp getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}


