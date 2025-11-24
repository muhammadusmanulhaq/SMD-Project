package com.example.smdproject2.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.DoctorDetailActivity;
import com.example.smdproject2.R;
import com.example.smdproject2.adapters.DoctorAdapter;
import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DoctorsFragment extends Fragment {
    private RecyclerView rvDoctors;
    private DoctorAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvNoDoctors;
    private TextInputEditText etSearch, etFilterFee;
    private Spinner spinnerFilterRating, spinnerFilterSpecialty;
    private FirestoreService firestoreService;
    private List<Doctor> allDoctors = new ArrayList<>();
    private String selectedSpecialty = "All";
    private String selectedRating = "All";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_doctors, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        firestoreService = FirestoreService.getInstance();
        rvDoctors = view.findViewById(R.id.rvDoctors);
        progressBar = view.findViewById(R.id.progressBar);
        tvNoDoctors = view.findViewById(R.id.tvNoDoctors);
        etSearch = view.findViewById(R.id.etSearch);
        spinnerFilterRating = view.findViewById(R.id.spinnerFilterRating);
        etFilterFee = view.findViewById(R.id.etFilterFee);
        spinnerFilterSpecialty = view.findViewById(R.id.spinnerFilterSpecialty);
        
        // Setup rating spinner (0-5)
        String[] ratings = {"All", "0.0", "1.0", "2.0", "3.0", "4.0", "5.0"};
        ArrayAdapter<String> ratingAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, ratings);
        ratingAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilterRating.setAdapter(ratingAdapter);

        adapter = new DoctorAdapter(new ArrayList<>(), doctor -> {
            Intent intent = new Intent(getContext(), DoctorDetailActivity.class);
            intent.putExtra("doctorId", doctor.getDoctorId());
            intent.putExtra("doctorName", doctor.getName());
            intent.putExtra("doctorSpecialty", doctor.getSpecialtyString());
            intent.putExtra("doctorRating", doctor.getRating());
            double fee = doctor.getConsultationFee() > 0 ? doctor.getConsultationFee() : doctor.getFee();
            intent.putExtra("doctorFee", fee);
            startActivity(intent);
        });

        rvDoctors.setLayoutManager(new LinearLayoutManager(getContext()));
        rvDoctors.setAdapter(adapter);

        // Setup search functionality
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Setup filter listeners
        spinnerFilterRating.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedRating = parent.getItemAtPosition(position).toString();
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        etFilterFee.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        spinnerFilterSpecialty.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSpecialty = parent.getItemAtPosition(position).toString();
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        loadDoctors();
    }

    private void applyFilters() {
        String searchQuery = etSearch.getText() != null ? etSearch.getText().toString().trim() : "";
        String feeStr = etFilterFee.getText() != null ? etFilterFee.getText().toString().trim() : "";
        
        List<Doctor> filtered = new ArrayList<>();
        
        for (Doctor doctor : allDoctors) {
            boolean matches = true;
            
            // Search filter
            if (!searchQuery.isEmpty()) {
                String lowerQuery = searchQuery.toLowerCase();
                if (!doctor.getName().toLowerCase().contains(lowerQuery) &&
                    !doctor.getSpecialtyString().toLowerCase().contains(lowerQuery)) {
                    matches = false;
                }
            }
            
            // Rating filter
            if (matches && !selectedRating.equals("All")) {
                try {
                    double minRating = Double.parseDouble(selectedRating);
                    if (doctor.getRating() < minRating) {
                        matches = false;
                    }
                } catch (NumberFormatException e) {
                    // Invalid rating, ignore filter
                }
            }
            
            // Fee filter
            if (matches && !feeStr.isEmpty()) {
                try {
                    double maxFee = Double.parseDouble(feeStr);
                    double doctorFee = doctor.getConsultationFee() > 0 ? doctor.getConsultationFee() : doctor.getFee();
                    if (doctorFee > maxFee) {
                        matches = false;
                    }
                } catch (NumberFormatException e) {
                    // Invalid fee, ignore filter
                }
            }
            
            // Specialty filter
            if (matches && !selectedSpecialty.equals("All")) {
                if (!doctor.getSpecialtyString().toLowerCase().contains(selectedSpecialty.toLowerCase())) {
                    matches = false;
                }
            }
            
            if (matches) {
                filtered.add(doctor);
            }
        }
        
        adapter.updateDoctors(filtered);
        
        // Update no doctors message
        if (adapter.getItemCount() == 0) {
            tvNoDoctors.setVisibility(View.VISIBLE);
            tvNoDoctors.setText("No doctors found");
        } else {
            tvNoDoctors.setVisibility(View.GONE);
        }
    }

    private void loadDoctors() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoDoctors.setVisibility(View.GONE);

        // Load only verified doctors
        firestoreService.getVerifiedDoctors(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                List<Doctor> doctors = new ArrayList<>();
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    Doctor doctor = doc.toObject(Doctor.class);
                    if (doctor != null) {
                        String docId = doc.getId();
                        doctor.setDoctorId(docId);
                        String existingDoctorId = doc.getString("doctorId");
                        if (existingDoctorId == null || !existingDoctorId.equals(docId)) {
                            doc.getReference().update("doctorId", docId);
                        }
                        doctors.add(doctor);
                    }
                }
                allDoctors = doctors;
                
                // Setup specialty spinner
                Set<String> specialties = new HashSet<>();
                specialties.add("All");
                for (Doctor doctor : doctors) {
                    if (doctor.getSpecialty() != null) {
                        specialties.addAll(doctor.getSpecialty());
                    }
                }
                List<String> specialtyList = new ArrayList<>(specialties);
                ArrayAdapter<String> specialtyAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, specialtyList);
                specialtyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerFilterSpecialty.setAdapter(specialtyAdapter);
                
                // Apply filters
                applyFilters();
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
    }
}


