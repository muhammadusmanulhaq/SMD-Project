package com.example.smdproject2;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentSnapshot;

public class DoctorVerificationDetailActivity extends AppCompatActivity {
    private TextView tvDoctorName, tvEmail, tvPhone, tvSpecialty, tvPmdcNumber;
    private MaterialButton btnCopyPmdc, btnVerifyOnPmdc, btnAccept, btnReject;
    private ProgressBar progressBar;
    private FirestoreService firestoreService;
    private FirebaseAuthService authService;
    private String doctorId;
    private Doctor doctor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_verification_detail);

        doctorId = getIntent().getStringExtra("doctorId");
        if (doctorId == null) {
            Toast.makeText(this, "Doctor ID not provided", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        firestoreService = FirestoreService.getInstance();
        authService = FirebaseAuthService.getInstance();

        tvDoctorName = findViewById(R.id.tvDoctorName);
        tvEmail = findViewById(R.id.tvEmail);
        tvPhone = findViewById(R.id.tvPhone);
        tvSpecialty = findViewById(R.id.tvSpecialty);
        tvPmdcNumber = findViewById(R.id.tvPmdcNumber);
        btnCopyPmdc = findViewById(R.id.btnCopyPmdc);
        btnVerifyOnPmdc = findViewById(R.id.btnVerifyOnPmdc);
        btnAccept = findViewById(R.id.btnAccept);
        btnReject = findViewById(R.id.btnReject);
        progressBar = findViewById(R.id.progressBar);

        btnCopyPmdc.setOnClickListener(v -> copyPmdcNumber());
        btnVerifyOnPmdc.setOnClickListener(v -> openPmdcWebsite());
        btnAccept.setOnClickListener(v -> acceptDoctor());
        btnReject.setOnClickListener(v -> rejectDoctor());

        loadDoctorDetails();
    }

    private void loadDoctorDetails() {
        progressBar.setVisibility(View.VISIBLE);
        firestoreService.getDoctor(doctorId, task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful() && task.getResult() != null) {
                doctor = task.getResult().toObject(Doctor.class);
                if (doctor != null) {
                    doctor.setDoctorId(doctorId);
                    displayDoctorDetails();
                } else {
                    Toast.makeText(this, "Error loading doctor details", Toast.LENGTH_SHORT).show();
                    finish();
                }
            } else {
                Toast.makeText(this, "Error loading doctor details", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void displayDoctorDetails() {
        tvDoctorName.setText(doctor.getName());
        tvEmail.setText(doctor.getEmail());
        tvPhone.setText(doctor.getPhone());
        tvSpecialty.setText(doctor.getSpecialtyString());
        tvPmdcNumber.setText(doctor.getPmdcNumber());
    }

    private void copyPmdcNumber() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("PMDC Number", doctor.getPmdcNumber());
        clipboard.setPrimaryClip(clip);
        Toast.makeText(this, "PMDC number copied to clipboard", Toast.LENGTH_SHORT).show();
    }

    private void openPmdcWebsite() {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.pmdc.pk"));
        startActivity(intent);
    }

    private void acceptDoctor() {
        progressBar.setVisibility(View.VISIBLE);
        String adminUserId = authService.getCurrentUser().getUid();
        firestoreService.verifyDoctor(doctorId, "accepted", adminUserId, null, task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                Toast.makeText(this, "Doctor verified successfully", Toast.LENGTH_SHORT).show();
                // Set result to trigger refresh in AdminDashboardActivity
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "Error verifying doctor: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void rejectDoctor() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Reject Doctor");
        builder.setMessage("Please provide a reason for rejection:");

        final TextInputLayout tilReason = new TextInputLayout(this);
        tilReason.setHint("Rejection Reason");
        final TextInputEditText etReason = new TextInputEditText(this);
        etReason.setHint("Enter reason...");
        tilReason.addView(etReason);
        tilReason.setPadding(50, 20, 50, 20);

        builder.setView(tilReason);
        builder.setPositiveButton("Reject", (dialog, which) -> {
            String reason = etReason.getText().toString().trim();
            if (TextUtils.isEmpty(reason)) {
                Toast.makeText(this, "Please provide a rejection reason", Toast.LENGTH_SHORT).show();
                return;
            }
            performRejection(reason);
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void performRejection(String reason) {
        progressBar.setVisibility(View.VISIBLE);
        String adminUserId = authService.getCurrentUser().getUid();
        firestoreService.verifyDoctor(doctorId, "rejected", adminUserId, reason, task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                Toast.makeText(this, "Doctor rejected", Toast.LENGTH_SHORT).show();
                // Set result to trigger refresh in AdminDashboardActivity
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "Error rejecting doctor: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}

