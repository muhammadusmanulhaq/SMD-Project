package com.example.smdproject2.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.R;
import com.example.smdproject2.models.Doctor;

import java.util.ArrayList;
import java.util.List;

public class PendingDoctorAdapter extends RecyclerView.Adapter<PendingDoctorAdapter.ViewHolder> {
    private List<Doctor> doctors;
    private OnDoctorClickListener listener;

    public interface OnDoctorClickListener {
        void onDoctorClick(Doctor doctor);
    }

    public PendingDoctorAdapter(List<Doctor> doctors, OnDoctorClickListener listener) {
        this.doctors = doctors != null ? doctors : new ArrayList<>();
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pending_doctor, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Doctor doctor = doctors.get(position);
        holder.tvDoctorName.setText(doctor.getName());
        holder.tvSpecialty.setText(doctor.getSpecialtyString());
        holder.tvPmdcNumber.setText("PMDC: " + (doctor.getPmdcNumber() != null ? doctor.getPmdcNumber() : "N/A"));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDoctorClick(doctor);
            }
        });
    }

    @Override
    public int getItemCount() {
        return doctors.size();
    }

    public void updateDoctors(List<Doctor> newDoctors) {
        this.doctors = newDoctors != null ? newDoctors : new ArrayList<>();
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDoctorName, tvSpecialty, tvPmdcNumber;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDoctorName = itemView.findViewById(R.id.tvDoctorName);
            tvSpecialty = itemView.findViewById(R.id.tvSpecialty);
            tvPmdcNumber = itemView.findViewById(R.id.tvPmdcNumber);
        }
    }
}

