package com.example.smdproject2;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.adapters.AppointmentAdapter;
import com.example.smdproject2.models.Appointment;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class MyAppointmentsActivity extends AppCompatActivity {
    private RecyclerView rvAppointments;
    private AppointmentAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvNoAppointments;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_appointments);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        rvAppointments = findViewById(R.id.rvAppointments);
        progressBar = findViewById(R.id.progressBar);
        tvNoAppointments = findViewById(R.id.tvNoAppointments);

        adapter = new AppointmentAdapter(new ArrayList<>());
        rvAppointments.setLayoutManager(new LinearLayoutManager(this));
        rvAppointments.setAdapter(adapter);

        loadAppointments();
    }

    private void loadAppointments() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoAppointments.setVisibility(View.GONE);

        String userId = authService.getCurrentUser().getUid();
        firestoreService.getUserAppointments(userId, task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful() && task.getResult() != null) {
                List<Appointment> appointments = new ArrayList<>();
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    Appointment appointment = doc.toObject(Appointment.class);
                    if (appointment != null) {
                        appointment.setAppointmentId(doc.getId());
                        appointments.add(appointment);
                    }
                }
                
                // Sort by date and time in memory
                appointments.sort((a1, a2) -> {
                    int dateCompare = a1.getDate().compareTo(a2.getDate());
                    if (dateCompare != 0) {
                        return dateCompare;
                    }
                    // If dates are equal, sort by time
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
                String errorMsg = "Error loading appointments";
                if (task.getException() != null) {
                    errorMsg += ": " + task.getException().getMessage();
                }
                tvNoAppointments.setText(errorMsg);
                rvAppointments.setVisibility(View.GONE);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAppointments();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

