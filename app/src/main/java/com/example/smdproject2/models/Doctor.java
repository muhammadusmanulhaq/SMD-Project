package com.example.smdproject2.models;

import com.google.firebase.Timestamp;

import java.util.List;

public class Doctor {
    private String doctorId;
    private String userId;
    private String name;
    private String email;
    private String phone;
    private List<String> specialty;
    private String pmdcNumber;
    private double rating;
    private int reviewCount;
    private double consultationFee;
    private int consultationDuration;
    private List<String> qualifications;
    private int experience;
    private String bio;
    private String verificationStatus; // "pending" | "accepted" | "rejected"
    private String rejectionReason;
    private Timestamp verifiedAt;
    private String verifiedBy;
    private Timestamp createdAt;
    private double fee; // Keep for backward compatibility
    private String image; // Keep for backward compatibility

    public Doctor() {
        // Default constructor required for Firestore
    }

    public Doctor(String doctorId, String name, List<String> specialty, double rating, double fee, String image) {
        this.doctorId = doctorId;
        this.name = name;
        this.specialty = specialty;
        this.rating = rating;
        this.fee = fee;
        this.image = image;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<String> getSpecialty() {
        return specialty;
    }

    public void setSpecialty(List<String> specialty) {
        this.specialty = specialty;
    }

    // Helper method to get specialty as comma-separated string for display
    public String getSpecialtyString() {
        if (specialty == null || specialty.isEmpty()) {
            return "";
        }
        return String.join(", ", specialty);
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public double getFee() {
        return fee;
    }

    public void setFee(double fee) {
        this.fee = fee;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPmdcNumber() {
        return pmdcNumber;
    }

    public void setPmdcNumber(String pmdcNumber) {
        this.pmdcNumber = pmdcNumber;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(double consultationFee) {
        this.consultationFee = consultationFee;
    }

    public int getConsultationDuration() {
        return consultationDuration;
    }

    public void setConsultationDuration(int consultationDuration) {
        this.consultationDuration = consultationDuration;
    }

    public List<String> getQualifications() {
        return qualifications;
    }

    public void setQualifications(List<String> qualifications) {
        this.qualifications = qualifications;
    }

    public int getExperience() {
        return experience;
    }

    public void setExperience(int experience) {
        this.experience = experience;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public Timestamp getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(Timestamp verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public String getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(String verifiedBy) {
        this.verifiedBy = verifiedBy;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}

