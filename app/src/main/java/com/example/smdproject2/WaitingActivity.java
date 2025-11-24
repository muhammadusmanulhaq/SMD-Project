package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

public class WaitingActivity extends AppCompatActivity {
    private TextView tvStatus, tvMessage;
    private ProgressBar progressBar;
    private MaterialButton btnResubmit;
    private ImageView btnRefresh;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private ListenerRegistration listenerRegistration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_waiting);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        tvStatus = findViewById(R.id.tvStatus);
        tvMessage = findViewById(R.id.tvMessage);
        progressBar = findViewById(R.id.progressBar);
        btnResubmit = findViewById(R.id.btnResubmit);
        btnRefresh = findViewById(R.id.btnRefresh);

        btnResubmit.setOnClickListener(v -> {
            Intent intent = new Intent(this, DoctorRegistrationActivity.class);
            startActivity(intent);
            finish();
        });

        btnRefresh.setOnClickListener(v -> {
            if (listenerRegistration != null) {
                listenerRegistration.remove();
            }
            setupRealtimeListener();
        });

        setupRealtimeListener();
    }

    private void setupRealtimeListener() {
        FirebaseUser user = authService.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Find doctor document by userId
        firestoreService.getDoctorByUserId(user.getUid(), task -> {
            if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                DocumentSnapshot doc = task.getResult();
                String doctorId = doc.getId();
                
                // Check current status first
                Doctor currentDoctor = doc.toObject(Doctor.class);
                if (currentDoctor != null) {
                    String currentStatus = currentDoctor.getVerificationStatus();
                    if ("accepted".equals(currentStatus)) {
                        // Already accepted, navigate to profile setup
                        Intent intent = new Intent(this, DoctorProfileSetupActivity.class);
                        startActivity(intent);
                        finish();
                        return;
                    } else if ("rejected".equals(currentStatus)) {
                        // Already rejected, show rejection reason
                        tvStatus.setText("Verification Rejected");
                        String reason = currentDoctor.getRejectionReason();
                        if (reason != null && !reason.isEmpty()) {
                            tvMessage.setText("Reason: " + reason);
                        } else {
                            tvMessage.setText("Your registration has been rejected. Please review your information and try again.");
                        }
                        btnResubmit.setVisibility(View.VISIBLE);
                        progressBar.setVisibility(View.GONE);
                    } else {
                        // Still pending, show waiting message
                        tvStatus.setText("Waiting for Verification");
                        tvMessage.setText("Your registration is being reviewed. Please wait for admin approval.");
                        btnResubmit.setVisibility(View.GONE);
                        progressBar.setVisibility(View.VISIBLE);
                    }
                }
                
                // Set up real-time listener on doctor document
                listenerRegistration = firestoreService.getDoctorRealtimeListener(doctorId, (snapshot, error) -> {
                    if (error != null) {
                        return;
                    }
                    if (snapshot != null && snapshot.exists()) {
                        Doctor doctor = snapshot.toObject(Doctor.class);
                        if (doctor != null) {
                            String status = doctor.getVerificationStatus();
                            if ("accepted".equals(status)) {
                                // Doctor verified, navigate to profile setup
                                if (listenerRegistration != null) {
                                    listenerRegistration.remove();
                                }
                                Intent intent = new Intent(this, DoctorProfileSetupActivity.class);
                                startActivity(intent);
                                finish();
                            } else if ("rejected".equals(status)) {
                                // Show rejection reason
                                tvStatus.setText("Verification Rejected");
                                String reason = doctor.getRejectionReason();
                                if (reason != null && !reason.isEmpty()) {
                                    tvMessage.setText("Reason: " + reason);
                                } else {
                                    tvMessage.setText("Your registration has been rejected. Please review your information and try again.");
                                }
                                btnResubmit.setVisibility(View.VISIBLE);
                                progressBar.setVisibility(View.GONE);
                            }
                        }
                    }
                });
            } else {
                // Doctor document not found, redirect to registration
                Toast.makeText(this, "Doctor registration not found. Please register again.", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, DoctorRegistrationActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
    }
}

