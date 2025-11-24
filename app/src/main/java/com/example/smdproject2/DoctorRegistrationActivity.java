package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

public class DoctorRegistrationActivity extends AppCompatActivity {
    private TextInputLayout tilName, tilEmail, tilPhone, tilPmdcNumber;
    private TextInputEditText etName, etEmail, etPhone, etPmdcNumber;
    private Spinner spinnerSpecialty;
    private MaterialButton btnSubmit;
    private ProgressBar progressBar;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;

    private static final String[] SPECIALTIES = {
        "Cardiology", "Neurology", "Pediatrics", "Dermatology", "Orthopedics",
        "Internal Medicine", "General Practice", "Psychiatry", "Oncology", "Gynecology"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_registration);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPhone = findViewById(R.id.tilPhone);
        tilPmdcNumber = findViewById(R.id.tilPmdcNumber);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPmdcNumber = findViewById(R.id.etPmdcNumber);
        spinnerSpecialty = findViewById(R.id.spinnerSpecialty);
        btnSubmit = findViewById(R.id.btnSubmit);
        progressBar = findViewById(R.id.progressBar);

        // Setup specialty spinner - white dropdown, black selected text
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, SPECIALTIES) {
            @Override
            public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                android.widget.TextView textView = (android.widget.TextView) view.findViewById(android.R.id.text1);
                textView.setTextColor(getResources().getColor(android.R.color.black));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                android.widget.TextView textView = (android.widget.TextView) view.findViewById(android.R.id.text1);
                textView.setTextColor(getResources().getColor(android.R.color.white));
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSpecialty.setAdapter(adapter);

        // Pre-fill email from Firebase Auth
        FirebaseUser user = authService.getCurrentUser();
        if (user != null && user.getEmail() != null) {
            etEmail.setText(user.getEmail());
            etEmail.setEnabled(false);
        }

        btnSubmit.setOnClickListener(v -> submitRegistration());
    }

    private void submitRegistration() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String pmdcNumber = etPmdcNumber.getText().toString().trim();
        String specialty = spinnerSpecialty.getSelectedItem().toString();

        if (validateInput(name, email, phone, pmdcNumber)) {
            progressBar.setVisibility(View.VISIBLE);

            FirebaseUser user = authService.getCurrentUser();
            if (user == null) {
                Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show();
                progressBar.setVisibility(View.GONE);
                return;
            }

            // Create doctor object
            Doctor doctor = new Doctor();
            doctor.setUserId(user.getUid());
            doctor.setName(name);
            doctor.setEmail(email);
            doctor.setPhone(phone);
            doctor.setPmdcNumber(pmdcNumber);
            List<String> specialties = new ArrayList<>();
            specialties.add(specialty);
            doctor.setSpecialty(specialties);
            doctor.setVerificationStatus("pending");
            doctor.setCreatedAt(Timestamp.now());
            doctor.setRating(0.0);
            doctor.setReviewCount(0);

            // Create doctor document
            firestoreService.createDoctor(user.getUid(), doctor, task -> {
                progressBar.setVisibility(View.GONE);
                if (task.isSuccessful()) {
                    Toast.makeText(this, "Registration submitted. Waiting for verification.", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, WaitingActivity.class);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this, "Registration failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private boolean validateInput(String name, String email, String phone, String pmdcNumber) {
        boolean valid = true;

        if (TextUtils.isEmpty(name)) {
            tilName.setError("Name is required");
            valid = false;
        } else {
            tilName.setError(null);
        }

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Email is required");
            valid = false;
        } else {
            tilEmail.setError(null);
        }

        if (TextUtils.isEmpty(phone)) {
            tilPhone.setError("Phone is required");
            valid = false;
        } else {
            tilPhone.setError(null);
        }

        if (TextUtils.isEmpty(pmdcNumber)) {
            tilPmdcNumber.setError("PMDC number is required");
            valid = false;
        } else {
            tilPmdcNumber.setError(null);
        }

        return valid;
    }
}

