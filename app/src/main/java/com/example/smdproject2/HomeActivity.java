package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.adapters.AppointmentAdapter;
import com.example.smdproject2.models.Appointment;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HomeActivity extends AppCompatActivity {
    private RecyclerView rvAppointments;
    private AppointmentAdapter adapter;
    private TextView tvWelcome, tvNoAppointments;
    private MaterialButton btnFindDoctor, btnMyAppointments, btnProfile;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        // Check if logged in
        if (!authService.isUserLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        tvWelcome = findViewById(R.id.tvWelcome);
        tvNoAppointments = findViewById(R.id.tvNoAppointments);
        rvAppointments = findViewById(R.id.rvAppointments);
        btnFindDoctor = findViewById(R.id.btnFindDoctor);
        btnMyAppointments = findViewById(R.id.btnMyAppointments);
        btnProfile = findViewById(R.id.btnProfile);

        // Set up RecyclerView
        adapter = new AppointmentAdapter(new ArrayList<>());
        rvAppointments.setLayoutManager(new LinearLayoutManager(this));
        rvAppointments.setAdapter(adapter);

        // Load user name
        loadUserName();

        // Load upcoming appointments
        loadUpcomingAppointments();

        btnFindDoctor.setOnClickListener(v -> {
            startActivity(new Intent(this, DoctorListActivity.class));
        });

        btnMyAppointments.setOnClickListener(v -> {
            startActivity(new Intent(this, MyAppointmentsActivity.class));
        });

        btnProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
        });
    }

    private void loadUserName() {
        String userId = authService.getCurrentUser().getUid();
        firestoreService.getUser(userId, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                DocumentSnapshot doc = task.getResult();
                String name = doc.getString("name");
                if (name != null && !name.isEmpty()) {
                    tvWelcome.setText("Welcome, " + name + "!");
                } else {
                    tvWelcome.setText("Welcome!");
                }
            } else {
                tvWelcome.setText("Welcome!");
            }
        });
    }

    private void loadUpcomingAppointments() {
        String userId = authService.getCurrentUser().getUid();
        firestoreService.getUpcomingAppointments(userId, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                List<Appointment> appointments = new ArrayList<>();
                Calendar now = Calendar.getInstance();
                String today = String.format("%04d-%02d-%02d", 
                    now.get(Calendar.YEAR), 
                    now.get(Calendar.MONTH) + 1, 
                    now.get(Calendar.DAY_OF_MONTH));
                String currentTime = String.format("%02d:%02d", 
                    now.get(Calendar.HOUR_OF_DAY), 
                    now.get(Calendar.MINUTE));
                
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    Appointment appointment = doc.toObject(Appointment.class);
                    if (appointment != null) {
                        String appointmentDate = appointment.getDate();
                        String appointmentTime = appointment.getTime();
                        String status = appointment.getStatus();
                        
                        // Filter for upcoming appointments only
                        // Include if status is "scheduled" or null (for backward compatibility)
                        if (status != null && !status.equals("scheduled")) {
                            continue; // Skip cancelled/completed appointments
                        }
                        
                        // Filter out past dates
                        if (appointmentDate != null) {
                            if (appointmentDate.compareTo(today) < 0) {
                                continue; // Skip past dates
                            }
                            
                            // Filter out appointments that are today but time has passed
                            if (appointmentDate.equals(today) && appointmentTime != null) {
                                if (appointmentTime.compareTo(currentTime) < 0) {
                                    continue; // Skip past appointments for today
                                }
                            }
                        }
                        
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
                
                // Limit to 3 most upcoming
                if (appointments.size() > 3) {
                    appointments = appointments.subList(0, 3);
                }
                
                adapter.updateAppointments(appointments);
                if (appointments.isEmpty()) {
                    tvNoAppointments.setVisibility(View.VISIBLE);
                    tvNoAppointments.setText("No upcoming appointments");
                    rvAppointments.setVisibility(View.GONE);
                } else {
                    tvNoAppointments.setVisibility(View.GONE);
                    rvAppointments.setVisibility(View.VISIBLE);
                }
            } else {
                tvNoAppointments.setVisibility(View.VISIBLE);
                String errorMsg = "No upcoming appointments";
                if (task.getException() != null) {
                    errorMsg = "Error: " + task.getException().getMessage();
                }
                tvNoAppointments.setText(errorMsg);
                rvAppointments.setVisibility(View.GONE);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUpcomingAppointments();
    }
}

