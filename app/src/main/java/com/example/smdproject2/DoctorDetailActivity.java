package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

public class DoctorDetailActivity extends AppCompatActivity {
    private TextView tvDoctorName, tvSpecialty, tvRating, tvFee, tvPatients, tvConsultationTime;
    private MaterialButton btnBook;
    private String doctorId, doctorName, doctorSpecialty;
    private double doctorRating, doctorFee;
    private com.example.smdproject2.services.FirestoreService firestoreService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_detail);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        firestoreService = com.example.smdproject2.services.FirestoreService.getInstance();
        doctorId = getIntent().getStringExtra("doctorId");
        doctorName = getIntent().getStringExtra("doctorName");
        doctorSpecialty = getIntent().getStringExtra("doctorSpecialty");
        doctorRating = getIntent().getDoubleExtra("doctorRating", 0.0);
        doctorFee = getIntent().getDoubleExtra("doctorFee", 0.0);

        tvDoctorName = findViewById(R.id.tvDoctorName);
        tvSpecialty = findViewById(R.id.tvSpecialty);
        tvRating = findViewById(R.id.tvRating);
        tvFee = findViewById(R.id.tvFee);
        tvPatients = findViewById(R.id.tvPatients);
        tvConsultationTime = findViewById(R.id.tvConsultationTime);
        btnBook = findViewById(R.id.btnBook);

        // Load full doctor details
        if (doctorId != null) {
            firestoreService.getDoctor(doctorId, task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    com.example.smdproject2.models.Doctor doctor = task.getResult().toObject(com.example.smdproject2.models.Doctor.class);
                    if (doctor != null) {
                        tvDoctorName.setText(doctor.getName());
                        tvSpecialty.setText(doctor.getSpecialtyString());
                        tvRating.setText("Rating: " + String.format("%.1f", doctor.getRating()));
                        double fee = doctor.getConsultationFee() > 0 ? doctor.getConsultationFee() : doctor.getFee();
                        tvFee.setText("Fee: PKR " + (int) fee);
                        tvPatients.setText("Patients: " + doctor.getReviewCount());
                        tvConsultationTime.setText("Consultation Time: " + doctor.getConsultationDuration() + " minutes");
                    }
                }
            });
        } else {
            // Fallback to intent extras if doctorId not available
            tvDoctorName.setText(doctorName);
            tvSpecialty.setText(doctorSpecialty);
            tvRating.setText("Rating: " + String.format("%.1f", doctorRating));
            tvFee.setText("Fee: PKR " + (int) doctorFee);
        }

        btnBook.setText("Chat with Doctor");
        btnBook.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra("doctorId", doctorId);
            intent.putExtra("doctorName", doctorName);
            startActivity(intent);
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

