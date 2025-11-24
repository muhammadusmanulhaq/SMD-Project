package com.example.smdproject2.dialogs;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.example.smdproject2.R;
import com.example.smdproject2.models.Appointment;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;

import java.util.Calendar;

public class AppointmentBookingDialog extends DialogFragment {
    private TextInputLayout tilDate, tilTime;
    private TextInputEditText etDate, etTime;
    private MaterialButton btnBook;
    private ProgressBar progressBar;
    private String chatId;
    private String doctorId;
    private String doctorName;
    private String doctorSpecialty;
    private double consultationFee;
    private OnAppointmentBookedListener listener;
    private Calendar selectedDate = Calendar.getInstance();
    private Calendar selectedTime = Calendar.getInstance();
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;

    public interface OnAppointmentBookedListener {
        void onAppointmentBooked(String appointmentId);
    }

    public static AppointmentBookingDialog newInstance(String chatId, String doctorId, String doctorName, String doctorSpecialty, double consultationFee) {
        AppointmentBookingDialog dialog = new AppointmentBookingDialog();
        Bundle args = new Bundle();
        args.putString("chatId", chatId);
        args.putString("doctorId", doctorId);
        args.putString("doctorName", doctorName);
        args.putString("doctorSpecialty", doctorSpecialty);
        args.putDouble("consultationFee", consultationFee);
        dialog.setArguments(args);
        return dialog;
    }

    public void setOnAppointmentBookedListener(OnAppointmentBookedListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getActivity());
        View view = getActivity().getLayoutInflater().inflate(R.layout.dialog_appointment_booking, null);

        Bundle args = getArguments();
        if (args != null) {
            chatId = args.getString("chatId");
            doctorId = args.getString("doctorId");
            doctorName = args.getString("doctorName");
            doctorSpecialty = args.getString("doctorSpecialty");
            consultationFee = args.getDouble("consultationFee", 0.0);
        }

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        tilDate = view.findViewById(R.id.tilDate);
        tilTime = view.findViewById(R.id.tilTime);
        etDate = view.findViewById(R.id.etDate);
        etTime = view.findViewById(R.id.etTime);
        btnBook = view.findViewById(R.id.btnBook);
        progressBar = view.findViewById(R.id.progressBar);

        etDate.setOnClickListener(v -> showDatePicker());
        etTime.setOnClickListener(v -> showTimePicker());

        btnBook.setOnClickListener(v -> bookAppointment());

        builder.setView(view);
        builder.setTitle("Book Appointment");
        builder.setNegativeButton("Cancel", null);

        return builder.create();
    }

    private void showDatePicker() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                getContext(),
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(year, month, dayOfMonth);
                    String dateStr = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    etDate.setText(dateStr);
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
        Calendar today = Calendar.getInstance();
        boolean isToday = selectedDate.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                         selectedDate.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                         selectedDate.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH);

        Calendar minTime = null;
        if (isToday) {
            minTime = (Calendar) now.clone();
            minTime.add(Calendar.HOUR_OF_DAY, 1);
        }

        final Calendar finalMinTime = minTime;
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                getContext(),
                (view, hourOfDay, minute) -> {
                    selectedTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedTime.set(Calendar.MINUTE, minute);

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
                            Toast.makeText(getContext(), "Cannot select time in the past. Please select a time at least 1 hour from now.", Toast.LENGTH_LONG).show();
                            return;
                        }
                    }

                    String timeStr = String.format("%02d:%02d", hourOfDay, minute);
                    etTime.setText(timeStr);
                },
                selectedTime.get(Calendar.HOUR_OF_DAY),
                selectedTime.get(Calendar.MINUTE),
                false
        );
        timePickerDialog.show();
    }

    private void bookAppointment() {
        String date = etDate.getText().toString().trim();
        String time = etTime.getText().toString().trim();

        if (TextUtils.isEmpty(date)) {
            tilDate.setError("Please select a date");
            return;
        }
        tilDate.setError(null);

        if (TextUtils.isEmpty(time)) {
            tilTime.setError("Please select a time");
            return;
        }
        tilTime.setError(null);

        // Validate time
        Calendar today = Calendar.getInstance();
        String[] dateParts = date.split("-");
        int year = Integer.parseInt(dateParts[0]);
        int month = Integer.parseInt(dateParts[1]) - 1;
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
            minDateTime.add(Calendar.HOUR_OF_DAY, 1);

            if (selectedDateTime.before(minDateTime)) {
                tilTime.setError("Cannot book appointment in the past. Please select a time at least 1 hour from now.");
                return;
            }
        }

        progressBar.setVisibility(View.VISIBLE);
        FirebaseUser user = authService.getCurrentUser();
        if (user == null) {
            Toast.makeText(getContext(), "User not authenticated", Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
            return;
        }

        firestoreService.getUser(user.getUid(), userTask -> {
            if (userTask.isSuccessful() && userTask.getResult() != null) {
                String patientName = userTask.getResult().getString("name");
                if (patientName == null) patientName = "Patient";

                firestoreService.createAppointmentFromChat(
                        user.getUid(), patientName, doctorId, doctorName, doctorSpecialty,
                        date, time, consultationFee, chatId, appointmentTask -> {
                            progressBar.setVisibility(View.GONE);
                            if (appointmentTask.isSuccessful() && appointmentTask.getResult() != null) {
                                String appointmentId = appointmentTask.getResult().getId();
                                Toast.makeText(getContext(), "Appointment booked successfully", Toast.LENGTH_SHORT).show();
                                if (listener != null) {
                                    listener.onAppointmentBooked(appointmentId);
                                }
                                dismiss();
                            } else {
                                Toast.makeText(getContext(), "Booking failed: " + appointmentTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            } else {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Error loading user data", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

