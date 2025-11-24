package com.example.smdproject2.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.R;
import com.example.smdproject2.adapters.AppointmentAdapter;
import com.example.smdproject2.models.Appointment;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AppointmentListTabFragment extends Fragment {
    private RecyclerView rvAppointments;
    private AppointmentAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvNoAppointments;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private String status;
    private boolean isDoctorView;

    public static AppointmentListTabFragment newInstance(String status, boolean isDoctorView) {
        AppointmentListTabFragment fragment = new AppointmentListTabFragment();
        Bundle args = new Bundle();
        args.putString("status", status);
        args.putBoolean("isDoctorView", isDoctorView);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_appointment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        if (args != null) {
            status = args.getString("status");
            isDoctorView = args.getBoolean("isDoctorView", false);
        }

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        rvAppointments = view.findViewById(R.id.rvAppointments);
        progressBar = view.findViewById(R.id.progressBar);
        tvNoAppointments = view.findViewById(R.id.tvNoAppointments);

        adapter = new AppointmentAdapter(new ArrayList<>(), isDoctorView, appointment -> {
            // Handle appointment click - could open detail view or join call
            if ("accepted".equals(appointment.getStatus())) {
                // Check if it's time to join call
                if (isAppointmentTime(appointment)) {
                    // Open call activity
                    Intent intent = new Intent(getContext(), com.example.smdproject2.CallActivity.class);
                    intent.putExtra("appointmentId", appointment.getAppointmentId());
                    startActivity(intent);
                }
            }
        }, (appointment, accept) -> {
            // Handle accept/reject for doctors
            if (isDoctorView && "pending".equals(appointment.getStatus())) {
                String newStatus = accept ? "accepted" : "rejected";
                firestoreService.updateAppointmentStatus(appointment.getAppointmentId(), newStatus, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(getContext(), 
                            accept ? "Appointment accepted" : "Appointment rejected", 
                            Toast.LENGTH_SHORT).show();
                        loadAppointments();
                        
                        // Send notification to patient
                        String notificationTitle = accept ? "Appointment Accepted" : "Appointment Rejected";
                        String notificationBody = accept 
                            ? String.format("Dr. %s has accepted your appointment on %s at %s", 
                                appointment.getDoctorName(), appointment.getDate(), appointment.getTime())
                            : String.format("Dr. %s has rejected your appointment", appointment.getDoctorName());
                        
                        firestoreService.createNotification(
                            appointment.getPatientId(), notificationTitle, notificationBody,
                            "appointment", appointment.getAppointmentId(), notificationTask -> {}
                        );
                    } else {
                        Toast.makeText(getContext(), "Error updating appointment", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });

        adapter.setOnRatingClickListener(appointment -> {
            // Show rating dialog
            com.example.smdproject2.dialogs.RatingDialog ratingDialog = 
                new com.example.smdproject2.dialogs.RatingDialog(getContext(), appointment, () -> {
                    // After rating is submitted, refresh the list
                    loadAppointments();
                });
            ratingDialog.show();
        });
        
        adapter.setOnDoneClickListener(appointment -> {
            // Update appointment status to completed
            firestoreService.updateAppointmentStatus(appointment.getAppointmentId(), "completed", task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(getContext(), "Appointment marked as done", Toast.LENGTH_SHORT).show();
                    
                    // Create notification for doctor
                    String notificationTitle = "Appointment Completed";
                    String notificationBody = String.format("Your appointment with %s on %s at %s has been completed", 
                        appointment.getPatientName() != null ? appointment.getPatientName() : "Patient",
                        appointment.getDate(),
                        appointment.getTime());
                    firestoreService.createNotification(
                        appointment.getDoctorId(), notificationTitle, notificationBody,
                        "appointment_completed", appointment.getAppointmentId(), null
                    );
                    
                    // Show rating dialog
                    com.example.smdproject2.dialogs.RatingDialog ratingDialog = 
                        new com.example.smdproject2.dialogs.RatingDialog(getContext(), appointment, () -> {
                            loadAppointments();
                        });
                    ratingDialog.show();
                } else {
                    Toast.makeText(getContext(), "Error updating appointment", Toast.LENGTH_SHORT).show();
                }
            });
        });

        rvAppointments.setLayoutManager(new LinearLayoutManager(getContext()));
        rvAppointments.setAdapter(adapter);

        loadAppointments();
    }

    private void loadAppointments() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoAppointments.setVisibility(View.GONE);

        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;

        String userId = user.getUid();

        // For history tab, we need to load ALL appointments and filter in memory
        // For other tabs, we can filter by status in the query
        String queryStatus = "completed".equals(status) ? null : status;
        
        if (isDoctorView) {
            // For doctors, we need to get the doctor document ID first
            firestoreService.getDoctorByUserId(userId, doctorTask -> {
                if (doctorTask.isSuccessful() && doctorTask.getResult() != null && doctorTask.getResult().exists()) {
                    String doctorDocId = doctorTask.getResult().getId();
                    // Load doctor appointments using doctor document ID
                    firestoreService.getDoctorAppointments(doctorDocId, queryStatus, task -> {
                        progressBar.setVisibility(View.GONE);
                        handleAppointmentsResult(task);
                    });
                } else {
                    progressBar.setVisibility(View.GONE);
                    tvNoAppointments.setVisibility(View.VISIBLE);
                    tvNoAppointments.setText("Doctor profile not found");
                    rvAppointments.setVisibility(View.GONE);
                }
            });
        } else {
            // Load patient appointments
            firestoreService.getPatientAppointments(userId, queryStatus, task -> {
                progressBar.setVisibility(View.GONE);
                handleAppointmentsResult(task);
            });
        }
    }

    private void handleAppointmentsResult(com.google.android.gms.tasks.Task<com.google.firebase.firestore.QuerySnapshot> task) {
        if (task.isSuccessful() && task.getResult() != null) {
            List<Appointment> appointments = new ArrayList<>();
            Calendar now = Calendar.getInstance();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            String today = dateFormat.format(now.getTime());

            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                Appointment appointment = doc.toObject(Appointment.class);
                if (appointment != null) {
                    appointment.setAppointmentId(doc.getId());
                    
                    // Filter based on status and date
                    if ("accepted".equals(status)) {
                        // For "Upcoming" tab, show accepted appointments that haven't passed
                        if (appointment.getDate().compareTo(today) >= 0) {
                            appointments.add(appointment);
                        }
                    } else if ("completed".equals(status)) {
                        // For "History" tab, show ALL skipped, rejected, and completed appointments
                        // regardless of date
                        String appointmentStatus = appointment.getStatus();
                        if ("completed".equals(appointmentStatus) || 
                            "skipped".equals(appointmentStatus) ||
                            "rejected".equals(appointmentStatus)) {
                            appointments.add(appointment);
                        }
                    } else {
                        // For "Pending" tab, show pending appointments
                        appointments.add(appointment);
                    }
                }
            }

            appointments.sort((a1, a2) -> {
                int dateCompare = a1.getDate().compareTo(a2.getDate());
                if (dateCompare != 0) {
                    return dateCompare;
                }
                return a1.getTime().compareTo(a2.getTime());
            });

            adapter.updateAppointments(appointments);
            if (appointments.isEmpty()) {
                tvNoAppointments.setVisibility(View.VISIBLE);
                tvNoAppointments.setText("No appointments found");
                rvAppointments.setVisibility(View.GONE);
            } else {
                tvNoAppointments.setVisibility(View.GONE);
                rvAppointments.setVisibility(View.VISIBLE);
            }
        } else {
            tvNoAppointments.setVisibility(View.VISIBLE);
            tvNoAppointments.setText("Error loading appointments");
            rvAppointments.setVisibility(View.GONE);
        }
    }

    private boolean isAppointmentTime(Appointment appointment) {
        Calendar now = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = dateFormat.format(now.getTime());
        
        if (appointment.getDate().equals(today)) {
            String[] timeParts = appointment.getTime().split(":");
            int hour = Integer.parseInt(timeParts[0]);
            int minute = Integer.parseInt(timeParts[1]);
            
            Calendar appointmentTime = Calendar.getInstance();
            appointmentTime.set(Calendar.HOUR_OF_DAY, hour);
            appointmentTime.set(Calendar.MINUTE, minute);
            appointmentTime.set(Calendar.SECOND, 0);
            
            // Allow joining 10 minutes before appointment time
            appointmentTime.add(Calendar.MINUTE, -10);
            
            return now.after(appointmentTime);
        }
        return false;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAppointments();
    }
}

