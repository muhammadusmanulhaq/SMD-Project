package com.example.smdproject2.fragments;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smdproject2.LoginActivity;
import com.example.smdproject2.R;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

public class ProfileFragment extends Fragment {
    private TextInputLayout tilName, tilPhone, tilEmail, tilConsultationFee, tilConsultationDuration;
    private TextInputEditText etName, etPhone, etEmail, etConsultationFee, etConsultationDuration;
    private MaterialButton btnSave, btnLogout;
    private ProgressBar progressBar;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private boolean isDoctor = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        tilName = view.findViewById(R.id.tilName);
        tilPhone = view.findViewById(R.id.tilPhone);
        tilEmail = view.findViewById(R.id.tilEmail);
        tilConsultationFee = view.findViewById(R.id.tilConsultationFee);
        tilConsultationDuration = view.findViewById(R.id.tilConsultationDuration);
        etName = view.findViewById(R.id.etName);
        etPhone = view.findViewById(R.id.etPhone);
        etEmail = view.findViewById(R.id.etEmail);
        etConsultationFee = view.findViewById(R.id.etConsultationFee);
        etConsultationDuration = view.findViewById(R.id.etConsultationDuration);
        btnSave = view.findViewById(R.id.btnSave);
        btnLogout = view.findViewById(R.id.btnLogout);
        progressBar = view.findViewById(R.id.progressBar);

        // Check if user is doctor
        FirebaseUser user = authService.getCurrentUser();
        if (user != null) {
            firestoreService.getUser(user.getUid(), task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    String userType = task.getResult().getString("userType");
                    isDoctor = "doctor".equals(userType);
                    if (isDoctor) {
                        tilConsultationFee.setVisibility(View.VISIBLE);
                        tilConsultationDuration.setVisibility(View.VISIBLE);
                    }
                    loadUserProfile();
                }
            });
        } else {
            loadUserProfile();
        }

        btnSave.setOnClickListener(v -> saveProfile());
        btnLogout.setOnClickListener(v -> logout());
        
        // Set email text color based on theme
        setEmailTextColor();
    }
    
    private void setEmailTextColor() {
        boolean isDarkTheme = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int textColor = isDarkTheme ? getResources().getColor(android.R.color.white, null) : getResources().getColor(android.R.color.black, null);
        etEmail.setTextColor(textColor);
    }

    private void loadUserProfile() {
        FirebaseUser user = authService.getCurrentUser();
        if (user != null) {
            etEmail.setText(user.getEmail());
            String userId = user.getUid();
            
            if (isDoctor) {
                // Load from doctors collection for doctors
                firestoreService.getDoctorByUserId(userId, doctorTask -> {
                    if (doctorTask.isSuccessful() && doctorTask.getResult() != null && doctorTask.getResult().exists()) {
                        com.example.smdproject2.models.Doctor doctor = doctorTask.getResult().toObject(com.example.smdproject2.models.Doctor.class);
                        if (doctor != null) {
                            etName.setText(doctor.getName());
                            etPhone.setText(doctor.getPhone());
                            if (doctor.getConsultationFee() > 0) {
                                etConsultationFee.setText(String.valueOf((int) doctor.getConsultationFee()));
                            }
                            if (doctor.getConsultationDuration() > 0) {
                                etConsultationDuration.setText(String.valueOf(doctor.getConsultationDuration()));
                            }
                        }
                    }
                });
            } else {
                // Load from users collection for patients
                firestoreService.getUser(userId, task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        DocumentSnapshot doc = task.getResult();
                        etName.setText(doc.getString("name"));
                        etPhone.setText(doc.getString("phone"));
                    }
                });
            }
        }
    }

    private void saveProfile() {
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            tilName.setError("Name is required");
            return;
        }
        tilName.setError(null);

        if (TextUtils.isEmpty(phone)) {
            tilPhone.setError("Phone is required");
            return;
        }
        tilPhone.setError(null);

        // Validate doctor-specific fields
        if (isDoctor) {
            String feeStr = etConsultationFee.getText().toString().trim();
            String durationStr = etConsultationDuration.getText().toString().trim();
            
            if (TextUtils.isEmpty(feeStr)) {
                tilConsultationFee.setError("Consultation fee is required");
                return;
            }
            tilConsultationFee.setError(null);
            
            if (TextUtils.isEmpty(durationStr)) {
                tilConsultationDuration.setError("Consultation duration is required");
                return;
            }
            tilConsultationDuration.setError(null);
        }

        progressBar.setVisibility(View.VISIBLE);
        String userId = authService.getCurrentUser().getUid();

        if (isDoctor) {
            // Update doctor-specific fields and also update users collection
            String feeStr = etConsultationFee.getText().toString().trim();
            String durationStr = etConsultationDuration.getText().toString().trim();
            
            firestoreService.getDoctorByUserId(userId, doctorTask -> {
                if (doctorTask.isSuccessful() && doctorTask.getResult() != null && doctorTask.getResult().exists()) {
                    String doctorId = doctorTask.getResult().getId();
                    java.util.Map<String, Object> updates = new java.util.HashMap<>();
                    updates.put("name", name);
                    updates.put("phone", phone);
                    double feeValue = Double.parseDouble(feeStr);
                    updates.put("consultationFee", feeValue);
                    updates.put("fee", feeValue); // Also update fee for backward compatibility
                    updates.put("consultationDuration", Integer.parseInt(durationStr));
                    
                    // Update doctors collection
                    firestoreService.updateDoctor(doctorId, updates, updateTask -> {
                        if (updateTask.isSuccessful()) {
                            // Also update users collection
                            firestoreService.updateUser(userId, name, phone, userTask -> {
                                progressBar.setVisibility(View.GONE);
                                if (userTask.isSuccessful()) {
                                    Toast.makeText(getContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(getContext(), "Profile updated, but user update failed", Toast.LENGTH_SHORT).show();
                                }
                            });
                        } else {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(getContext(), "Update failed: " + updateTask.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Doctor profile not found", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Update users collection for patients
            firestoreService.updateUser(userId, name, phone, userTask -> {
                progressBar.setVisibility(View.GONE);
                if (userTask.isSuccessful()) {
                    Toast.makeText(getContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Update failed: " + userTask.getException().getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void logout() {
        authService.signOut();
        Intent intent = new Intent(getContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        if (getActivity() != null) {
            getActivity().finish();
        }
    }
}


