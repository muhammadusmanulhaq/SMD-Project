package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.adapters.PendingDoctorAdapter;
import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AdminDashboardActivity extends AppCompatActivity {
    private RecyclerView rvPendingDoctors;
    private ProgressBar progressBar;
    private TextView tvNoPendingDoctors;
    private ImageView btnRefresh, btnLogout;
    private PendingDoctorAdapter adapter;
    private FirestoreService firestoreService;
    private FirebaseAuthService authService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        firestoreService = FirestoreService.getInstance();
        authService = FirebaseAuthService.getInstance();

        rvPendingDoctors = findViewById(R.id.rvPendingDoctors);
        progressBar = findViewById(R.id.progressBar);
        tvNoPendingDoctors = findViewById(R.id.tvNoPendingDoctors);
        btnRefresh = findViewById(R.id.btnRefresh);
        btnLogout = findViewById(R.id.btnLogout);

        adapter = new PendingDoctorAdapter(new ArrayList<>(), doctor -> {
            Intent intent = new Intent(this, DoctorVerificationDetailActivity.class);
            intent.putExtra("doctorId", doctor.getDoctorId());
            startActivityForResult(intent, 100);
        });

        rvPendingDoctors.setLayoutManager(new LinearLayoutManager(this));
        rvPendingDoctors.setAdapter(adapter);

        btnRefresh.setOnClickListener(v -> loadPendingDoctors());
        btnLogout.setOnClickListener(v -> logout());

        loadPendingDoctors();
    }

    private void loadPendingDoctors() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoPendingDoctors.setVisibility(View.GONE);

        firestoreService.getPendingDoctors(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful() && task.getResult() != null) {
                List<Doctor> doctors = new ArrayList<>();
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    Doctor doctor = doc.toObject(Doctor.class);
                    if (doctor != null) {
                        doctor.setDoctorId(doc.getId());
                        doctors.add(doctor);
                    }
                }
                adapter.updateDoctors(doctors);
                if (doctors.isEmpty()) {
                    tvNoPendingDoctors.setVisibility(View.VISIBLE);
                    rvPendingDoctors.setVisibility(View.GONE);
                } else {
                    tvNoPendingDoctors.setVisibility(View.GONE);
                    rvPendingDoctors.setVisibility(View.VISIBLE);
                }
            } else {
                tvNoPendingDoctors.setVisibility(View.VISIBLE);
                tvNoPendingDoctors.setText("Error loading pending doctors");
                rvPendingDoctors.setVisibility(View.GONE);
            }
        });
    }

    private void logout() {
        authService.signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            // Refresh the list after accept/reject
            loadPendingDoctors();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Don't auto-refresh on resume, user can use refresh button
    }
}

