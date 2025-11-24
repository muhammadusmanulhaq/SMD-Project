package com.example.smdproject2;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentReference;

import java.util.Calendar;

public class  BookingActivity extends AppCompatActivity {
    private TextView tvDoctorName, tvSpecialty;
    private TextInputLayout tilDate, tilTime;
    private TextInputEditText etDate, etTime;
    private MaterialButton btnConfirm;
    private ProgressBar progressBar;
    private String doctorId, doctorName, doctorSpecialty;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private Calendar selectedDate = Calendar.getInstance();
    private Calendar selectedTime = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        doctorId = getIntent().getStringExtra("doctorId");
        doctorName = getIntent().getStringExtra("doctorName");
        doctorSpecialty = getIntent().getStringExtra("doctorSpecialty");

        tvDoctorName = findViewById(R.id.tvDoctorName);
        tvSpecialty = findViewById(R.id.tvSpecialty);
        tilDate = findViewById(R.id.tilDate);
        tilTime = findViewById(R.id.tilTime);
        etDate = findViewById(R.id.etDate);
        etTime = findViewById(R.id.etTime);
        btnConfirm = findViewById(R.id.btnConfirm);
        progressBar = findViewById(R.id.progressBar);

        tvDoctorName.setText(doctorName);
        tvSpecialty.setText(doctorSpecialty);

        etDate.setOnClickListener(v -> showDatePicker());
        etTime.setOnClickListener(v -> showTimePicker());

        btnConfirm.setOnClickListener(v -> confirmBooking());
    }

    private void showDatePicker() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(year, month, dayOfMonth);
                    String dateStr = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    etDate.setText(dateStr);
                    // Clear time if date changed to ensure user selects valid time
                    etTime.setText("");
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }

    private void showTimePicker() {
        Calendar now = Calendar.getInstance();
        Calendar minTime = null;
        
        // Check if selected date is today
        Calendar today = Calendar.getInstance();
        boolean isToday = selectedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                         selectedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                         selectedDate.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH);
        
        if (isToday) {
            // If today, set minimum time to current time + 1 hour buffer
            minTime = (Calendar) now.clone();
            minTime.add(Calendar.HOUR_OF_DAY, 1);
        }
        
        final Calendar finalMinTime = minTime;
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    selectedTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedTime.set(Calendar.MINUTE, minute);
                    
                    // Validate if time is in the past for today
                    if (isToday && finalMinTime != null) {
                        Calendar selectedDateTime = Calendar.getInstance();
                        selectedDateTime.set(Calendar.YEAR, selectedDate.get(Calendar.YEAR));
                        selectedDateTime.set(Calendar.MONTH, selectedDate.get(Calendar.MONTH));
                        selectedDateTime.set(Calendar.DAY_OF_MONTH, selectedDate.get(Calendar.DAY_OF_MONTH));
                        selectedDateTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                        selectedDateTime.set(Calendar.MINUTE, minute);
                        selectedDateTime.set(Calendar.SECOND, 0);
                        selectedDateTime.set(Calendar.MILLISECOND, 0);
                        
                        if (selectedDateTime.before(finalMinTime)) {
                            Toast.makeText(this, "Cannot select time in the past. Please select a time at least 1 hour from now.", Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    
                    String timeStr = String.format("%02d:%02d", hourOfDay, minute);
                    etTime.setText(timeStr);
                },
                selectedTime.get(Calendar.HOUR_OF_DAY),
                selectedTime.get(Calendar.MINUTE),
                false  // Use 24-hour format instead of 12-hour format
        );
        timePickerDialog.show();
    }

    private void confirmBooking() {
        String date = etDate.getText().toString().trim();
        String time = etTime.getText().toString().trim();

        if (date.isEmpty()) {
            tilDate.setError("Please select a date");
            return;
        }
        tilDate.setError(null);

        if (time.isEmpty()) {
            tilTime.setError("Please select a time");
            return;
        }
        tilTime.setError(null);

        // Validate that time is not in the past if date is today
        Calendar now = Calendar.getInstance();
        Calendar today = Calendar.getInstance();
        String[] dateParts = date.split("-");
        int year = Integer.parseInt(dateParts[0]);
        int month = Integer.parseInt(dateParts[1]) - 1; // Calendar months are 0-based
        int day = Integer.parseInt(dateParts[2]);
        
        boolean isToday = year == today.get(Calendar.YEAR) &&
                          month == today.get(Calendar.MONTH) &&
                          day == today.get(Calendar.DAY_OF_MONTH);
        
        if (isToday) {
            String[] timeParts = time.split(":");
            int hour = Integer.parseInt(timeParts[0]);
            int minute = Integer.parseInt(timeParts[1]);
            
            Calendar selectedDateTime = Calendar.getInstance();
            selectedDateTime.set(year, month, day, hour, minute, 0);
            selectedDateTime.set(Calendar.MILLISECOND, 0);
            
            Calendar minDateTime = Calendar.getInstance();
            minDateTime.add(Calendar.HOUR_OF_DAY, 1); // At least 1 hour from now
            
            if (selectedDateTime.before(minDateTime)) {
                tilTime.setError("Cannot book appointment in the past. Please select a time at least 1 hour from now.");
                return;
            }
        }

        progressBar.setVisibility(View.VISIBLE);
        String userId = authService.getCurrentUser().getUid();

        firestoreService.createAppointment(userId, doctorId, doctorName, doctorSpecialty, date, time, task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                Toast.makeText(this, "Appointment booked successfully", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Booking failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

