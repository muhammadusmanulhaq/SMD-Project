package com.example.smdproject2.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.R;
import com.example.smdproject2.models.HealthRecord;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BloodPressureAdapter extends RecyclerView.Adapter<BloodPressureAdapter.ViewHolder> {
    private List<HealthRecord> records;
    private OnEditClickListener editListener;

    public interface OnEditClickListener {
        void onEdit(HealthRecord record);
    }

    public BloodPressureAdapter(List<HealthRecord> records, OnEditClickListener editListener) {
        this.records = records != null ? records : new ArrayList<>();
        this.editListener = editListener;
    }

    public void updateRecords(List<HealthRecord> records) {
        this.records = records != null ? records : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_blood_pressure, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HealthRecord record = records.get(position);
        
        holder.tvBPValue.setText(record.getSystolic() + "/" + record.getDiastolic());
        holder.tvPulse.setText("Pulse: " + record.getPulse());

        // Format date
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            Calendar cal = Calendar.getInstance();
            cal.setTime(inputFormat.parse(record.getDate()));
            holder.tvDate.setText(outputFormat.format(cal.getTime()));
        } catch (Exception e) {
            holder.tvDate.setText(record.getDate());
        }

        // Format time
        try {
            String[] timeParts = record.getTime().split(":");
            int hour = Integer.parseInt(timeParts[0]);
            int minute = Integer.parseInt(timeParts[1]);
            String amPm = hour >= 12 ? "PM" : "AM";
            int displayHour = hour > 12 ? hour - 12 : (hour == 0 ? 12 : hour);
            holder.tvTime.setText(String.format(Locale.getDefault(), "%02d:%02d %s", displayHour, minute, amPm));
        } catch (Exception e) {
            holder.tvTime.setText(record.getTime());
        }

        holder.btnEdit.setOnClickListener(v -> {
            if (editListener != null) {
                editListener.onEdit(record);
            }
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvBPValue, tvPulse, tvDate, tvTime;
        com.google.android.material.button.MaterialButton btnEdit;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBPValue = itemView.findViewById(R.id.tvBPValue);
            tvPulse = itemView.findViewById(R.id.tvPulse);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvTime = itemView.findViewById(R.id.tvTime);
            btnEdit = itemView.findViewById(R.id.btnEdit);
        }
    }
}


