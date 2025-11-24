package com.example.smdproject2.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smdproject2.R;
import com.example.smdproject2.models.HealthRecord;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatsGraphFragment extends Fragment {
    private LineChart lineChart;
    private MaterialButton btnBloodPressure, btnPulse;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private String period; // "days", "weeks", "months"
    private List<HealthRecord> allRecords = new ArrayList<>();
    private boolean showingBloodPressure = true;

    public static StatsGraphFragment newInstance(String period) {
        StatsGraphFragment fragment = new StatsGraphFragment();
        Bundle args = new Bundle();
        args.putString("period", period);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats_graph, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            period = getArguments().getString("period", "days");
        }

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        lineChart = view.findViewById(R.id.lineChart);
        btnBloodPressure = view.findViewById(R.id.btnBloodPressure);
        btnPulse = view.findViewById(R.id.btnPulse);

        setupChart();
        updateButtonStates();
        loadData();

        btnBloodPressure.setOnClickListener(v -> {
            showingBloodPressure = true;
            updateButtonStates();
            updateChart();
        });

        btnPulse.setOnClickListener(v -> {
            showingBloodPressure = false;
            updateButtonStates();
            updateChart();
        });
    }

    private void setupChart() {
        lineChart.getDescription().setEnabled(false);
        lineChart.setTouchEnabled(true);
        lineChart.setDragEnabled(true);
        lineChart.setScaleEnabled(true);
        lineChart.setPinchZoom(true);
        lineChart.setBackgroundColor(Color.TRANSPARENT);
        lineChart.getLegend().setTextColor(Color.WHITE);
        lineChart.getLegend().setEnabled(true);
        lineChart.setNoDataText("No data available");
        lineChart.setNoDataTextColor(Color.WHITE);

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextColor(Color.WHITE);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);

        YAxis leftAxis = lineChart.getAxisLeft();
        leftAxis.setTextColor(Color.WHITE);
        leftAxis.setDrawGridLines(true);
        leftAxis.setGridColor(Color.parseColor("#40FFFFFF"));

        YAxis rightAxis = lineChart.getAxisRight();
        rightAxis.setEnabled(false);
    }

    private void updateButtonStates() {
        if (showingBloodPressure) {
            btnBloodPressure.setBackgroundTintList(getResources().getColorStateList(R.color.dark_gray, getContext().getTheme()));
            btnBloodPressure.setTextColor(getResources().getColor(R.color.white, getContext().getTheme()));
            btnPulse.setBackgroundTintList(getResources().getColorStateList(R.color.white, getContext().getTheme()));
            btnPulse.setTextColor(getResources().getColor(R.color.dark_gray, getContext().getTheme()));
        } else {
            btnPulse.setBackgroundTintList(getResources().getColorStateList(R.color.dark_gray, getContext().getTheme()));
            btnPulse.setTextColor(getResources().getColor(R.color.white, getContext().getTheme()));
            btnBloodPressure.setBackgroundTintList(getResources().getColorStateList(R.color.white, getContext().getTheme()));
            btnBloodPressure.setTextColor(getResources().getColor(R.color.dark_gray, getContext().getTheme()));
        }
    }

    private void loadData() {
        String userId = authService.getCurrentUser().getUid();
        Calendar endDate = Calendar.getInstance();
        Calendar startDate = Calendar.getInstance();

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        switch (period) {
            case "days":
                startDate.add(Calendar.DAY_OF_YEAR, -7);
                break;
            case "weeks":
                startDate.add(Calendar.WEEK_OF_YEAR, -4);
                break;
            case "months":
                startDate.add(Calendar.MONTH, -6);
                break;
        }

        String startDateStr = dateFormat.format(startDate.getTime());
        String endDateStr = dateFormat.format(endDate.getTime());
        
        android.util.Log.d("StatsGraphFragment", "Loading data for period: " + period);
        android.util.Log.d("StatsGraphFragment", "Date range: " + startDateStr + " to " + endDateStr);
        android.util.Log.d("StatsGraphFragment", "User ID: " + userId);

        firestoreService.getHealthRecordsByDateRange(userId, "blood_pressure", startDateStr, endDateStr, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                allRecords.clear();
                android.util.Log.d("StatsGraphFragment", "Query returned " + task.getResult().getDocuments().size() + " documents");
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    HealthRecord record = doc.toObject(HealthRecord.class);
                    if (record != null) {
                        record.setRecordId(doc.getId());
                        allRecords.add(record);
                        android.util.Log.d("StatsGraphFragment", "Record date: " + record.getDate() + ", Systolic: " + record.getSystolic());
                    }
                }
                android.util.Log.d("StatsGraphFragment", "Total records loaded: " + allRecords.size());
                // If no records from date range query, try getting all records and filter in memory
                if (allRecords.isEmpty()) {
                    android.util.Log.d("StatsGraphFragment", "No records from date range query, trying fallback...");
                    firestoreService.getHealthRecords(userId, "blood_pressure", allTask -> {
                        if (allTask.isSuccessful() && allTask.getResult() != null) {
                            allRecords.clear();
                            for (DocumentSnapshot doc : allTask.getResult().getDocuments()) {
                                HealthRecord record = doc.toObject(HealthRecord.class);
                                if (record != null) {
                                    record.setRecordId(doc.getId());
                                    // Filter by date range in memory
                                    String recordDate = record.getDate();
                                    if (recordDate != null && recordDate.compareTo(startDateStr) >= 0 && recordDate.compareTo(endDateStr) <= 0) {
                                        allRecords.add(record);
                                    }
                                }
                            }
                            updateChart();
                        } else {
                            // Error getting all records
                            if (allTask.getException() != null) {
                                android.util.Log.e("StatsGraphFragment", "Error loading health records: " + allTask.getException().getMessage());
                            }
                            allRecords.clear();
                            updateChart();
                        }
                    });
                } else {
                    // Update chart after data is loaded
                    updateChart();
                }
            } else {
                // Query failed - try getting all records and filter in memory
                if (task.getException() != null) {
                    android.util.Log.e("StatsGraphFragment", "Date range query failed: " + task.getException().getMessage());
                }
                firestoreService.getHealthRecords(userId, "blood_pressure", allTask -> {
                    if (allTask.isSuccessful() && allTask.getResult() != null) {
                        android.util.Log.d("StatsGraphFragment", "Fallback query returned " + allTask.getResult().getDocuments().size() + " documents");
                        allRecords.clear();
                        for (DocumentSnapshot doc : allTask.getResult().getDocuments()) {
                            HealthRecord record = doc.toObject(HealthRecord.class);
                            if (record != null) {
                                record.setRecordId(doc.getId());
                                // Filter by date range in memory
                                String recordDate = record.getDate();
                                if (recordDate != null && recordDate.compareTo(startDateStr) >= 0 && recordDate.compareTo(endDateStr) <= 0) {
                                    allRecords.add(record);
                                    android.util.Log.d("StatsGraphFragment", "Filtered record date: " + recordDate);
                                }
                            }
                        }
                        android.util.Log.d("StatsGraphFragment", "Total filtered records: " + allRecords.size());
                        updateChart();
                    } else {
                        // Error getting all records
                        if (allTask.getException() != null) {
                            android.util.Log.e("StatsGraphFragment", "Error loading health records: " + allTask.getException().getMessage());
                        }
                        allRecords.clear();
                        updateChart();
                    }
                });
            }
        });
    }

    private void updateChart() {
        if (showingBloodPressure) {
            setupBloodPressureChart();
        } else {
            setupPulseChart();
        }
    }

    private void setupBloodPressureChart() {
        Map<String, List<HealthRecord>> recordsByDate = groupRecordsByDate();
        List<Entry> systolicEntries = new ArrayList<>();
        List<Entry> diastolicEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        if (recordsByDate.isEmpty()) {
            // No data - clear chart
            lineChart.clear();
            lineChart.invalidate();
            return;
        }

        int index = 0;
        // Sort by key to ensure chronological order
        List<Map.Entry<String, List<HealthRecord>>> sortedEntries = new ArrayList<>(recordsByDate.entrySet());
        sortedEntries.sort((e1, e2) -> e1.getKey().compareTo(e2.getKey()));

        for (Map.Entry<String, List<HealthRecord>> entry : sortedEntries) {
            List<HealthRecord> dayRecords = entry.getValue();
            
            if (dayRecords == null || dayRecords.isEmpty()) {
                continue;
            }
            
            // Calculate averages
            double avgSystolic = 0;
            double avgDiastolic = 0;
            for (HealthRecord record : dayRecords) {
                avgSystolic += record.getSystolic();
                avgDiastolic += record.getDiastolic();
            }
            avgSystolic /= dayRecords.size();
            avgDiastolic /= dayRecords.size();

            systolicEntries.add(new Entry(index, (float) avgSystolic));
            diastolicEntries.add(new Entry(index, (float) avgDiastolic));
            labels.add(entry.getKey());

            index++;
        }

        if (systolicEntries.isEmpty()) {
            lineChart.clear();
            lineChart.invalidate();
            return;
        }

        LineDataSet systolicDataSet = new LineDataSet(systolicEntries, "Systolic");
        systolicDataSet.setColor(Color.RED); // Use standard red for better visibility
        systolicDataSet.setCircleColor(Color.RED);
        systolicDataSet.setLineWidth(3f);
        systolicDataSet.setCircleRadius(5f);
        systolicDataSet.setValueTextColor(Color.WHITE);
        systolicDataSet.setDrawCircles(true);
        systolicDataSet.setDrawValues(false);
        systolicDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        LineDataSet diastolicDataSet = new LineDataSet(diastolicEntries, "Diastolic");
        diastolicDataSet.setColor(Color.CYAN); // Use standard cyan for better visibility
        diastolicDataSet.setCircleColor(Color.CYAN);
        diastolicDataSet.setLineWidth(3f);
        diastolicDataSet.setCircleRadius(5f);
        diastolicDataSet.setValueTextColor(Color.WHITE);
        diastolicDataSet.setDrawCircles(true);
        diastolicDataSet.setDrawValues(false);
        diastolicDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        LineData lineData = new LineData(systolicDataSet, diastolicDataSet);
        lineChart.setData(lineData);

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int idx = (int) value;
                if (idx >= 0 && idx < labels.size()) {
                    return labels.get(idx);
                }
                return "";
            }
        });
        if (labels.size() > 0) {
            xAxis.setLabelCount(Math.min(labels.size(), 10), false);
        }

        YAxis leftAxis = lineChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(200f);

        lineChart.notifyDataSetChanged();
        lineChart.invalidate();
    }

    private void setupPulseChart() {
        Map<String, List<HealthRecord>> recordsByDate = groupRecordsByDate();
        List<Entry> pulseEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        if (recordsByDate.isEmpty()) {
            // No data - clear chart
            lineChart.clear();
            lineChart.invalidate();
            return;
        }

        int index = 0;
        // Sort by key to ensure chronological order
        List<Map.Entry<String, List<HealthRecord>>> sortedEntries = new ArrayList<>(recordsByDate.entrySet());
        sortedEntries.sort((e1, e2) -> e1.getKey().compareTo(e2.getKey()));

        for (Map.Entry<String, List<HealthRecord>> entry : sortedEntries) {
            List<HealthRecord> dayRecords = entry.getValue();
            
            if (dayRecords == null || dayRecords.isEmpty()) {
                continue;
            }
            
            // Calculate average
            double avgPulse = 0;
            for (HealthRecord record : dayRecords) {
                avgPulse += record.getPulse();
            }
            avgPulse /= dayRecords.size();

            pulseEntries.add(new Entry(index, (float) avgPulse));
            labels.add(entry.getKey());

            index++;
        }

        if (pulseEntries.isEmpty()) {
            lineChart.clear();
            lineChart.invalidate();
            return;
        }

        LineDataSet pulseDataSet = new LineDataSet(pulseEntries, "Pulse");
        pulseDataSet.setColor(Color.YELLOW); // Use standard yellow for better visibility
        pulseDataSet.setCircleColor(Color.YELLOW);
        pulseDataSet.setLineWidth(3f);
        pulseDataSet.setCircleRadius(5f);
        pulseDataSet.setValueTextColor(Color.WHITE);
        pulseDataSet.setDrawCircles(true);
        pulseDataSet.setDrawValues(false);
        pulseDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        LineData lineData = new LineData(pulseDataSet);
        lineChart.setData(lineData);

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int idx = (int) value;
                if (idx >= 0 && idx < labels.size()) {
                    return labels.get(idx);
                }
                return "";
            }
        });
        if (labels.size() > 0) {
            xAxis.setLabelCount(Math.min(labels.size(), 10), false);
        }

        YAxis leftAxis = lineChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(120f);

        lineChart.notifyDataSetChanged();
        lineChart.invalidate();
    }

    private Map<String, List<HealthRecord>> groupRecordsByDate() {
        Map<String, List<HealthRecord>> grouped = new HashMap<>();
        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat outputFormat = getDateFormat();

        for (HealthRecord record : allRecords) {
            String key;
            try {
                Calendar cal = Calendar.getInstance();
                cal.setTime(inputFormat.parse(record.getDate()));
                
                if (period.equals("weeks")) {
                    // Group by week (start of week)
                    int weekOfYear = cal.get(Calendar.WEEK_OF_YEAR);
                    int year = cal.get(Calendar.YEAR);
                    cal.clear();
                    cal.set(Calendar.WEEK_OF_YEAR, weekOfYear);
                    cal.set(Calendar.YEAR, year);
                    cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                    key = outputFormat.format(cal.getTime());
                } else if (period.equals("months")) {
                    // Group by month
                    int month = cal.get(Calendar.MONTH);
                    int year = cal.get(Calendar.YEAR);
                    cal.clear();
                    cal.set(Calendar.MONTH, month);
                    cal.set(Calendar.YEAR, year);
                    cal.set(Calendar.DAY_OF_MONTH, 1);
                    key = outputFormat.format(cal.getTime());
                } else {
                    // Group by day
                    key = outputFormat.format(cal.getTime());
                }
            } catch (Exception e) {
                key = record.getDate();
            }

            if (!grouped.containsKey(key)) {
                grouped.put(key, new ArrayList<>());
            }
            grouped.get(key).add(record);
        }
        return grouped;
    }

    private SimpleDateFormat getDateFormat() {
        switch (period) {
            case "days":
                return new SimpleDateFormat("MMM dd", Locale.getDefault());
            case "weeks":
                return new SimpleDateFormat("MMM dd", Locale.getDefault()); // Week start date
            case "months":
                return new SimpleDateFormat("MMM yyyy", Locale.getDefault());
            default:
                return new SimpleDateFormat("MMM dd", Locale.getDefault());
        }
    }
}

