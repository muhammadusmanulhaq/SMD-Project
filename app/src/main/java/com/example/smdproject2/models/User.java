package com.example.smdproject2.models;

import com.google.firebase.Timestamp;

public class User {
    private String userId;
    private String name;
    private String phone;
    private String email;
    private String userType; // "patient" | "doctor" | "admin"
    private Timestamp createdAt;

    public User() {
        // Default constructor required for Firestore
    }

    public User(String userId, String name, String phone, String email) {
        this.userId = userId;
        this.name = name;
        this.phone = phone;
        this.email = email;
    }

    public User(String userId, String name, String phone, String email, String userType, Timestamp createdAt) {
        this.userId = userId;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.userType = userType;
        this.createdAt = createdAt;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUserType() {
        return userType;
    }

    public void setUserType(String userType) {
        this.userType = userType;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}


