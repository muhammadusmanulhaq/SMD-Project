package com.example.smdproject2.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.R;
import com.example.smdproject2.adapters.BloodPressureAdapter;
import com.example.smdproject2.dialogs.BloodPressureDialog;
import com.example.smdproject2.models.HealthRecord;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class StatsTodayFragment extends Fragment {
    private MaterialCardView cardAddBP;
    private MaterialButton btnAddBP;
    private RecyclerView rvBloodPressure;
    private TextView tvNoRecords;
    private BloodPressureAdapter adapter;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private List<HealthRecord> todayRecords = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats_today, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        cardAddBP = view.findViewById(R.id.cardAddBP);
        btnAddBP = view.findViewById(R.id.btnAddBP);
        rvBloodPressure = view.findViewById(R.id.rvBloodPressure);
        tvNoRecords = view.findViewById(R.id.tvNoRecords);

        adapter = new BloodPressureAdapter(new ArrayList<>(), record -> {
            BloodPressureDialog dialog = BloodPressureDialog.newInstance(record);
            dialog.setOnSaveListener(updatedRecord -> {
                updatedRecord.setRecordId(record.getRecordId());
                String userId = authService.getCurrentUser().getUid();
                firestoreService.updateHealthRecord(userId, record.getRecordId(), updatedRecord, task -> {
                    if (task.isSuccessful()) {
                        loadTodayRecords();
                    }
                });
            });
            dialog.show(getParentFragmentManager(), "edit_bp");
        });

        rvBloodPressure.setLayoutManager(new LinearLayoutManager(getContext()));
        rvBloodPressure.setAdapter(adapter);

        btnAddBP.setOnClickListener(v -> {
            BloodPressureDialog dialog = new BloodPressureDialog();
            dialog.setOnSaveListener(record -> {
                String userId = authService.getCurrentUser().getUid();
                firestoreService.createHealthRecord(userId, record, task -> {
                    if (task.isSuccessful()) {
                        loadTodayRecords();
                    }
                });
            });
            dialog.show(getParentFragmentManager(), "add_bp");
        });

        loadTodayRecords();
    }

    private void loadTodayRecords() {
        String userId = authService.getCurrentUser().getUid();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = dateFormat.format(Calendar.getInstance().getTime());

        firestoreService.getHealthRecordsByDate(userId, "blood_pressure", today, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                todayRecords.clear();
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    HealthRecord record = doc.toObject(HealthRecord.class);
                    if (record != null) {
                        record.setRecordId(doc.getId());
                        todayRecords.add(record);
                    }
                }

                // Sort by time (most recent first)
                Collections.sort(todayRecords, (r1, r2) -> r2.getTime().compareTo(r1.getTime()));

                adapter.updateRecords(todayRecords);

                // Always show the Add Blood Pressure card so users can add multiple entries
                cardAddBP.setVisibility(View.VISIBLE);
                
                if (todayRecords.isEmpty()) {
                    rvBloodPressure.setVisibility(View.GONE);
                    tvNoRecords.setVisibility(View.GONE);
                } else {
                    rvBloodPressure.setVisibility(View.VISIBLE);
                    tvNoRecords.setVisibility(View.GONE);
                }
            } else {
                // Query failed - try getting all records and filter in memory
                if (task.getException() != null) {
                    android.util.Log.e("StatsTodayFragment", "Error loading today's records: " + task.getException().getMessage());
                }
                // Fallback: get all records and filter by today's date
                firestoreService.getHealthRecords(userId, "blood_pressure", allTask -> {
                    if (allTask.isSuccessful() && allTask.getResult() != null) {
                        todayRecords.clear();
                        for (DocumentSnapshot doc : allTask.getResult().getDocuments()) {
                            HealthRecord record = doc.toObject(HealthRecord.class);
                            if (record != null && today.equals(record.getDate())) {
                                record.setRecordId(doc.getId());
                                todayRecords.add(record);
                            }
                        }
                        // Sort by time (most recent first)
                        Collections.sort(todayRecords, (r1, r2) -> r2.getTime().compareTo(r1.getTime()));
                        adapter.updateRecords(todayRecords);
                        
                        cardAddBP.setVisibility(View.VISIBLE);
                        if (todayRecords.isEmpty()) {
                            rvBloodPressure.setVisibility(View.GONE);
                            tvNoRecords.setVisibility(View.GONE);
                        } else {
                            rvBloodPressure.setVisibility(View.VISIBLE);
                            tvNoRecords.setVisibility(View.GONE);
                        }
                    } else {
                        cardAddBP.setVisibility(View.VISIBLE);
                        rvBloodPressure.setVisibility(View.GONE);
                        tvNoRecords.setVisibility(View.GONE);
                    }
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTodayRecords();
    }
}


