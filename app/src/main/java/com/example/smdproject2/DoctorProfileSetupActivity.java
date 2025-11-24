package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class DoctorProfileSetupActivity extends AppCompatActivity {
    private TextInputLayout tilName, tilPhone, tilConsultationFee, tilConsultationDuration, tilQualifications, tilExperience, tilBio;
    private TextInputEditText etName, etPhone, etConsultationFee, etConsultationDuration, etQualifications, etExperience, etBio;
    private MaterialButton btnSave;
    private ProgressBar progressBar;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private String doctorId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_profile_setup);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        tilName = findViewById(R.id.tilName);
        tilPhone = findViewById(R.id.tilPhone);
        tilConsultationFee = findViewById(R.id.tilConsultationFee);
        tilConsultationDuration = findViewById(R.id.tilConsultationDuration);
        tilQualifications = findViewById(R.id.tilQualifications);
        tilExperience = findViewById(R.id.tilExperience);
        tilBio = findViewById(R.id.tilBio);
        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etConsultationFee = findViewById(R.id.etConsultationFee);
        etConsultationDuration = findViewById(R.id.etConsultationDuration);
        etQualifications = findViewById(R.id.etQualifications);
        etExperience = findViewById(R.id.etExperience);
        etBio = findViewById(R.id.etBio);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);

        btnSave.setOnClickListener(v -> saveProfile());

        loadExistingProfile();
    }

    private void loadExistingProfile() {
        FirebaseUser user = authService.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        firestoreService.getDoctorByUserId(user.getUid(), task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                Doctor doctor = task.getResult().toObject(Doctor.class);
                if (doctor != null) {
                    doctorId = task.getResult().getId();
                    if (doctor.getName() != null) {
                        etName.setText(doctor.getName());
                    }
                    if (doctor.getPhone() != null) {
                        etPhone.setText(doctor.getPhone());
                    }
                    if (doctor.getConsultationFee() > 0) {
                        etConsultationFee.setText(String.valueOf((int) doctor.getConsultationFee()));
                    }
                    if (doctor.getConsultationDuration() > 0) {
                        etConsultationDuration.setText(String.valueOf(doctor.getConsultationDuration()));
                    }
                    if (doctor.getQualifications() != null && !doctor.getQualifications().isEmpty()) {
                        etQualifications.setText(String.join(", ", doctor.getQualifications()));
                    }
                    if (doctor.getExperience() > 0) {
                        etExperience.setText(String.valueOf(doctor.getExperience()));
                    }
                    if (doctor.getBio() != null) {
                        etBio.setText(doctor.getBio());
                    }
                }
            }
        });
    }

    private void saveProfile() {
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String feeStr = etConsultationFee.getText().toString().trim();
        String durationStr = etConsultationDuration.getText().toString().trim();
        String qualificationsStr = etQualifications.getText().toString().trim();
        String experienceStr = etExperience.getText().toString().trim();
        String bio = etBio.getText().toString().trim();

        if (validateInput(name, phone, feeStr, durationStr, qualificationsStr, experienceStr, bio)) {
            progressBar.setVisibility(View.VISIBLE);

            FirebaseUser user = authService.getCurrentUser();
            if (user == null) {
                Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show();
                progressBar.setVisibility(View.GONE);
                return;
            }

            // Get doctor document first
            firestoreService.getDoctorByUserId(user.getUid(), task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    String docId = task.getResult().getId();
                    
                    // Parse qualifications
                    List<String> qualifications = new ArrayList<>();
                    if (!qualificationsStr.isEmpty()) {
                        String[] quals = qualificationsStr.split(",");
                        for (String qual : quals) {
                            qualifications.add(qual.trim());
                        }
                    }

                    // Update doctor document
                    java.util.Map<String, Object> updates = new java.util.HashMap<>();
                    updates.put("name", name);
                    updates.put("phone", phone);
                    double feeValue = Double.parseDouble(feeStr);
                    updates.put("consultationFee", feeValue);
                    updates.put("fee", feeValue); // Also update fee for backward compatibility
                    updates.put("consultationDuration", Integer.parseInt(durationStr));
                    updates.put("qualifications", qualifications);
                    updates.put("experience", Integer.parseInt(experienceStr));
                    updates.put("bio", bio);

                    firestoreService.updateDoctor(docId, updates, updateTask -> {
                        if (updateTask.isSuccessful()) {
                            // Also update users collection
                            firestoreService.updateUser(user.getUid(), name, phone, userUpdateTask -> {
                                progressBar.setVisibility(View.GONE);
                                if (userUpdateTask.isSuccessful()) {
                                    Toast.makeText(this, "Profile saved successfully", Toast.LENGTH_SHORT).show();
                                    Intent intent = new Intent(this, DoctorMainActivity.class);
                                    startActivity(intent);
                                    finish();
                                } else {
                                    Toast.makeText(this, "Profile saved, but user update failed", Toast.LENGTH_SHORT).show();
                                    Intent intent = new Intent(this, DoctorMainActivity.class);
                                    startActivity(intent);
                                    finish();
                                }
                            });
                        } else {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(this, "Error saving profile: " + updateTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                } else {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error loading doctor profile", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private boolean validateInput(String name, String phone, String fee, String duration, String qualifications, String experience, String bio) {
        boolean valid = true;

        if (TextUtils.isEmpty(name)) {
            tilName.setError("Name is required");
            valid = false;
        } else {
            tilName.setError(null);
        }

        if (TextUtils.isEmpty(phone)) {
            tilPhone.setError("Phone is required");
            valid = false;
        } else {
            tilPhone.setError(null);
        }

        if (TextUtils.isEmpty(fee)) {
            tilConsultationFee.setError("Consultation fee is required");
            valid = false;
        } else {
            try {
                double feeValue = Double.parseDouble(fee);
                if (feeValue <= 0) {
                    tilConsultationFee.setError("Fee must be greater than 0");
                    valid = false;
                } else {
                    tilConsultationFee.setError(null);
                }
            } catch (NumberFormatException e) {
                tilConsultationFee.setError("Invalid fee amount");
                valid = false;
            }
        }

        if (TextUtils.isEmpty(duration)) {
            tilConsultationDuration.setError("Consultation duration is required");
            valid = false;
        } else {
            try {
                int durationValue = Integer.parseInt(duration);
                if (durationValue <= 0) {
                    tilConsultationDuration.setError("Duration must be greater than 0");
                    valid = false;
                } else {
                    tilConsultationDuration.setError(null);
                }
            } catch (NumberFormatException e) {
                tilConsultationDuration.setError("Invalid duration");
                valid = false;
            }
        }

        if (TextUtils.isEmpty(qualifications)) {
            tilQualifications.setError("Qualifications are required");
            valid = false;
        } else {
            tilQualifications.setError(null);
        }

        if (TextUtils.isEmpty(experience)) {
            tilExperience.setError("Experience is required");
            valid = false;
        } else {
            try {
                int expValue = Integer.parseInt(experience);
                if (expValue < 0) {
                    tilExperience.setError("Experience cannot be negative");
                    valid = false;
                } else {
                    tilExperience.setError(null);
                }
            } catch (NumberFormatException e) {
                tilExperience.setError("Invalid experience");
                valid = false;
            }
        }

        if (TextUtils.isEmpty(bio)) {
            tilBio.setError("Bio is required");
            valid = false;
        } else {
            tilBio.setError(null);
        }

        return valid;
    }
}

