package com.example.smdproject2.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smdproject2.NotificationsActivity;
import com.example.smdproject2.R;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DoctorDashboardFragment extends Fragment {
    private TextView tvTodayAppointments, tvTotalPatients, tvRating, tvReviewCount, tvNotificationBadge;
    private ImageView ivBell;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_doctor_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        tvTodayAppointments = view.findViewById(R.id.tvTodayAppointments);
        tvTotalPatients = view.findViewById(R.id.tvTotalPatients);
        tvRating = view.findViewById(R.id.tvRating);
        tvReviewCount = view.findViewById(R.id.tvReviewCount);
        ivBell = view.findViewById(R.id.ivBell);
        tvNotificationBadge = view.findViewById(R.id.tvNotificationBadge);

        ivBell.setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), NotificationsActivity.class);
            startActivity(intent);
        });

        loadDashboardData();
        loadUnreadNotificationCount();
    }
    
    private void loadUnreadNotificationCount() {
        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;
        
        firestoreService.getUnreadNotificationCount(user.getUid(), task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                int count = task.getResult().size();
                if (count > 0) {
                    tvNotificationBadge.setText(String.valueOf(count));
                    tvNotificationBadge.setVisibility(View.VISIBLE);
                } else {
                    tvNotificationBadge.setVisibility(View.GONE);
                }
            } else {
                tvNotificationBadge.setVisibility(View.GONE);
            }
        });
    }

    private void loadDashboardData() {
        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;

        // Get doctor by userId
        firestoreService.getDoctorByUserId(user.getUid(), task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                DocumentSnapshot doc = task.getResult();
                String doctorId = doc.getId();
                
                // Load doctor stats
                com.example.smdproject2.models.Doctor doctor = doc.toObject(com.example.smdproject2.models.Doctor.class);
                if (doctor != null) {
                    tvRating.setText(String.format(Locale.getDefault(), "%.1f", doctor.getRating()));
                    tvReviewCount.setText(String.valueOf(doctor.getReviewCount()));
                }

                // Load today's appointments
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                String today = dateFormat.format(Calendar.getInstance().getTime());
                
                firestoreService.getDoctorAppointments(doctorId, "accepted", appointmentsTask -> {
                    if (appointmentsTask.isSuccessful() && appointmentsTask.getResult() != null) {
                        int todayCount = 0;
                        int totalPatients = 0;
                        java.util.Set<String> patientIds = new java.util.HashSet<>();
                        
                        for (DocumentSnapshot appointmentDoc : appointmentsTask.getResult().getDocuments()) {
                            com.example.smdproject2.models.Appointment appointment = appointmentDoc.toObject(com.example.smdproject2.models.Appointment.class);
                            if (appointment != null) {
                                if (today.equals(appointment.getDate())) {
                                    todayCount++;
                                }
                                if (appointment.getPatientId() != null) {
                                    patientIds.add(appointment.getPatientId());
                                }
                            }
                        }
                        
                        tvTodayAppointments.setText(String.valueOf(todayCount));
                        tvTotalPatients.setText(String.valueOf(patientIds.size()));
                    }
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboardData();
        loadUnreadNotificationCount();
    }
}

