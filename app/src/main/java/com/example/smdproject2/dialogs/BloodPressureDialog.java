package com.example.smdproject2.dialogs;

import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.smdproject2.R;
import com.example.smdproject2.models.HealthRecord;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class BloodPressureDialog extends DialogFragment {
    private TextInputLayout tilSystolic, tilDiastolic, tilPulse;
    private TextInputEditText etSystolic, etDiastolic, etPulse;
    private TextView tvDate, tvTime;
    private MaterialButton btnSave;
    private HealthRecord existingRecord;
    private OnSaveListener listener;
    private Calendar selectedTime = Calendar.getInstance();
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
    private SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
    private SimpleDateFormat timeStorageFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private SimpleDateFormat dateStorageFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    public interface OnSaveListener {
        void onSave(HealthRecord record);
    }

    public static BloodPressureDialog newInstance(HealthRecord record) {
        BloodPressureDialog dialog = new BloodPressureDialog();
        dialog.existingRecord = record;
        return dialog;
    }

    public void setOnSaveListener(OnSaveListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_blood_pressure, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tilSystolic = view.findViewById(R.id.tilSystolic);
        tilDiastolic = view.findViewById(R.id.tilDiastolic);
        tilPulse = view.findViewById(R.id.tilPulse);
        etSystolic = view.findViewById(R.id.etSystolic);
        etDiastolic = view.findViewById(R.id.etDiastolic);
        etPulse = view.findViewById(R.id.etPulse);
        tvDate = view.findViewById(R.id.tvDate);
        tvTime = view.findViewById(R.id.tvTime);
        btnSave = view.findViewById(R.id.btnSave);

        TextView tvDialogTitle = view.findViewById(R.id.tvDialogTitle);
        if (existingRecord != null) {
            tvDialogTitle.setText("Edit Blood Pressure");
            etSystolic.setText(String.valueOf(existingRecord.getSystolic()));
            etDiastolic.setText(String.valueOf(existingRecord.getDiastolic()));
            etPulse.setText(String.valueOf(existingRecord.getPulse()));
            
            // Parse existing time
            try {
                String[] timeParts = existingRecord.getTime().split(":");
                selectedTime.set(Calendar.HOUR_OF_DAY, Integer.parseInt(timeParts[0]));
                selectedTime.set(Calendar.MINUTE, Integer.parseInt(timeParts[1]));
            } catch (Exception e) {
                // Use current time if parsing fails
            }
        } else {
            tvDialogTitle.setText("Add Blood Pressure");
        }

        // Set current date (today only)
        Calendar today = Calendar.getInstance();
        tvDate.setText("Date: " + dateFormat.format(today.getTime()));
        tvTime.setText("Time: " + timeFormat.format(selectedTime.getTime()));

        tvTime.setOnClickListener(v -> showTimePicker());

        btnSave.setOnClickListener(v -> saveBloodPressure());
    }

    private void showTimePicker() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                getContext(),
                (view, hourOfDay, minute) -> {
                    selectedTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedTime.set(Calendar.MINUTE, minute);
                    tvTime.setText("Time: " + timeFormat.format(selectedTime.getTime()));
                },
                selectedTime.get(Calendar.HOUR_OF_DAY),
                selectedTime.get(Calendar.MINUTE),
                true // 12-hour format for display
        );
        timePickerDialog.show();
    }

    private void saveBloodPressure() {
        String systolicStr = etSystolic.getText().toString().trim();
        String diastolicStr = etDiastolic.getText().toString().trim();
        String pulseStr = etPulse.getText().toString().trim();

        if (TextUtils.isEmpty(systolicStr)) {
            tilSystolic.setError("Systolic is required");
            return;
        }
        tilSystolic.setError(null);

        if (TextUtils.isEmpty(diastolicStr)) {
            tilDiastolic.setError("Diastolic is required");
            return;
        }
        tilDiastolic.setError(null);

        if (TextUtils.isEmpty(pulseStr)) {
            tilPulse.setError("Pulse is required");
            return;
        }
        tilPulse.setError(null);

        try {
            int systolic = Integer.parseInt(systolicStr);
            int diastolic = Integer.parseInt(diastolicStr);
            int pulse = Integer.parseInt(pulseStr);

            if (systolic < 50 || systolic > 250) {
                tilSystolic.setError("Systolic must be between 50 and 250");
                return;
            }

            if (diastolic < 30 || diastolic > 150) {
                tilDiastolic.setError("Diastolic must be between 30 and 150");
                return;
            }

            if (pulse < 30 || pulse > 200) {
                tilPulse.setError("Pulse must be between 30 and 200");
                return;
            }

            Calendar today = Calendar.getInstance();
            String dateStr = dateStorageFormat.format(today.getTime());
            String timeStr = timeStorageFormat.format(selectedTime.getTime());

            HealthRecord record = existingRecord != null ? existingRecord : new HealthRecord();
            record.setType("blood_pressure");
            record.setSystolic(systolic);
            record.setDiastolic(diastolic);
            record.setPulse(pulse);
            record.setDate(dateStr);
            record.setTime(timeStr);
            record.setSource("manual");

            if (listener != null) {
                listener.onSave(record);
            }
            dismiss();

        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Please enter valid numbers", Toast.LENGTH_SHORT).show();
        }
    }
}

