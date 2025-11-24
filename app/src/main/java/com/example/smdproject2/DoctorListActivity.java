package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.adapters.DoctorAdapter;
import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.services.FirestoreService;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class DoctorListActivity extends AppCompatActivity {
    private RecyclerView rvDoctors;
    private DoctorAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvNoDoctors;
    private FirestoreService firestoreService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_list);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        firestoreService = FirestoreService.getInstance();
        rvDoctors = findViewById(R.id.rvDoctors);
        progressBar = findViewById(R.id.progressBar);
        tvNoDoctors = findViewById(R.id.tvNoDoctors);

        adapter = new DoctorAdapter(new ArrayList<>(), doctor -> {
            Intent intent = new Intent(this, DoctorDetailActivity.class);
            intent.putExtra("doctorId", doctor.getDoctorId());
            intent.putExtra("doctorName", doctor.getName());
            intent.putExtra("doctorSpecialty", doctor.getSpecialtyString());
            intent.putExtra("doctorRating", doctor.getRating());
            intent.putExtra("doctorFee", doctor.getFee());
            startActivity(intent);
        });

        rvDoctors.setLayoutManager(new LinearLayoutManager(this));
        rvDoctors.setAdapter(adapter);

        loadDoctors();
    }

    private void loadDoctors() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoDoctors.setVisibility(View.GONE);

        // First, initialize sample doctors if needed
        firestoreService.initializeSampleDoctors(initTask -> {
            // Then load all doctors
            firestoreService.getAllDoctors(task -> {
                progressBar.setVisibility(View.GONE);
                if (task.isSuccessful()) {
                    List<Doctor> doctors = new ArrayList<>();
                    for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                        Doctor doctor = doc.toObject(Doctor.class);
                        if (doctor != null) {
                            // Always use document ID as doctorId (source of truth)
                            String docId = doc.getId();
                            doctor.setDoctorId(docId);
                            // Update document if doctorId field is missing or different
                            String existingDoctorId = doc.getString("doctorId");
                            if (existingDoctorId == null || !existingDoctorId.equals(docId)) {
                                doc.getReference().update("doctorId", docId);
                            }
                            doctors.add(doctor);
                        }
                    }
                    adapter.updateDoctors(doctors);
                    if (doctors.isEmpty()) {
                        tvNoDoctors.setVisibility(View.VISIBLE);
                        tvNoDoctors.setText("No doctors available");
                    } else {
                        tvNoDoctors.setVisibility(View.GONE);
                    }
                } else {
                    tvNoDoctors.setVisibility(View.VISIBLE);
                    tvNoDoctors.setText("Error loading doctors: " + task.getException().getMessage());
                }
            });
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

