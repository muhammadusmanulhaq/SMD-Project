package com.example.smdproject2.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.R;
import com.example.smdproject2.models.Appointment;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.AppointmentViewHolder> {
    private List<Appointment> appointments;
    private boolean isDoctorView;
    private OnAppointmentClickListener clickListener;
    private OnAppointmentActionListener actionListener;
    private OnRatingClickListener ratingListener;
    private OnDoneClickListener doneListener;

    public interface OnAppointmentClickListener {
        void onAppointmentClick(Appointment appointment);
    }

    public interface OnAppointmentActionListener {
        void onAppointmentAction(Appointment appointment, boolean accept);
    }
    
    public interface OnRatingClickListener {
        void onRatingClick(Appointment appointment);
    }
    
    public interface OnDoneClickListener {
        void onDoneClick(Appointment appointment);
    }

    public AppointmentAdapter(List<Appointment> appointments) {
        this.appointments = appointments != null ? appointments : new ArrayList<>();
    }

    public AppointmentAdapter(List<Appointment> appointments, boolean isDoctorView, 
                              OnAppointmentClickListener clickListener,
                              OnAppointmentActionListener actionListener) {
        this.appointments = appointments != null ? appointments : new ArrayList<>();
        this.isDoctorView = isDoctorView;
        this.clickListener = clickListener;
        this.actionListener = actionListener;
    }
    
    public void setOnRatingClickListener(OnRatingClickListener listener) {
        this.ratingListener = listener;
    }
    
    public void setOnDoneClickListener(OnDoneClickListener listener) {
        this.doneListener = listener;
    }

    @NonNull
    @Override
    public AppointmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_appointment, parent, false);
        return new AppointmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AppointmentViewHolder holder, int position) {
        Appointment appointment = appointments.get(position);
        
        if (isDoctorView) {
            holder.tvDoctorName.setText(appointment.getPatientName() != null ? appointment.getPatientName() : "Patient");
            holder.tvSpecialty.setText("Patient");
        } else {
            holder.tvDoctorName.setText(appointment.getDoctorName());
            holder.tvSpecialty.setText(appointment.getDoctorSpecialty());
        }
        
        holder.tvDate.setText("Date: " + appointment.getDate());
        holder.tvTime.setText("Time: " + appointment.getTime());
        holder.tvStatus.setText("Status: " + appointment.getStatus());
        
        // Set status color based on status
        String status = appointment.getStatus();
        int statusColor;
        if ("completed".equals(status)) {
            statusColor = holder.itemView.getContext().getResources().getColor(android.R.color.holo_green_dark, null);
        } else if ("rejected".equals(status)) {
            statusColor = holder.itemView.getContext().getResources().getColor(android.R.color.holo_red_dark, null);
        } else if ("accepted".equals(status)) {
            statusColor = holder.itemView.getContext().getResources().getColor(android.R.color.holo_blue_dark, null);
        } else if ("pending".equals(status)) {
            statusColor = holder.itemView.getContext().getResources().getColor(android.R.color.holo_orange_dark, null);
        } else if ("skipped".equals(status)) {
            statusColor = holder.itemView.getContext().getResources().getColor(R.color.dark_gray, null);
        } else {
            statusColor = holder.itemView.getContext().getResources().getColor(R.color.dark_gray, null);
        }
        holder.tvStatus.setTextColor(statusColor);

        // Show action buttons
        View llActionButtons = holder.itemView.findViewById(R.id.llActionButtons);
        if (isDoctorView && "pending".equals(appointment.getStatus())) {
            if (llActionButtons != null) {
                llActionButtons.setVisibility(View.VISIBLE);
            }
            holder.btnAccept.setVisibility(View.VISIBLE);
            holder.btnReject.setVisibility(View.VISIBLE);
            holder.btnJoinCall.setVisibility(View.GONE);
            holder.btnAccept.setOnClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onAppointmentAction(appointment, true);
                }
            });
            holder.btnReject.setOnClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onAppointmentAction(appointment, false);
                }
            });
        } else if ("accepted".equals(appointment.getStatus())) {
            if (llActionButtons != null) {
                llActionButtons.setVisibility(View.GONE);
            }
            holder.btnAccept.setVisibility(View.GONE);
            holder.btnReject.setVisibility(View.GONE);
            
            // Show Join Call button only if it's 10 minutes before appointment time
            boolean canJoin = isAppointmentJoinable(appointment);
            boolean canDone = isAppointmentTimePassed(appointment);
            
            if (canJoin || canDone) {
                holder.llJoinRateButtons.setVisibility(View.VISIBLE);
                holder.btnJoinCall.setVisibility(canJoin ? View.VISIBLE : View.GONE);
                holder.btnDone.setVisibility(canDone && !isDoctorView ? View.VISIBLE : View.GONE);
                holder.btnRate.setVisibility(View.GONE);
                
                if (canJoin) {
                    holder.btnJoinCall.setOnClickListener(v -> {
                        if (clickListener != null) {
                            clickListener.onAppointmentClick(appointment);
                        }
                    });
                }
                
                if (canDone && !isDoctorView) {
                    holder.btnDone.setOnClickListener(v -> {
                        if (doneListener != null) {
                            doneListener.onDoneClick(appointment);
                        }
                    });
                }
            } else {
                holder.llJoinRateButtons.setVisibility(View.GONE);
                holder.btnJoinCall.setVisibility(View.GONE);
                holder.btnDone.setVisibility(View.GONE);
            }
            holder.btnRate.setVisibility(View.GONE);
        } else if ("completed".equals(appointment.getStatus()) && !isDoctorView) {
            // Show Rate button for completed appointments (patients only)
            if (llActionButtons != null) {
                llActionButtons.setVisibility(View.GONE);
            }
            holder.btnAccept.setVisibility(View.GONE);
            holder.btnReject.setVisibility(View.GONE);
            holder.btnJoinCall.setVisibility(View.GONE);
            holder.btnDone.setVisibility(View.GONE);
            holder.llJoinRateButtons.setVisibility(View.VISIBLE);
            holder.btnRate.setVisibility(View.VISIBLE);
            holder.btnRate.setOnClickListener(v -> {
                if (ratingListener != null) {
                    ratingListener.onRatingClick(appointment);
                }
            });
        } else {
            if (llActionButtons != null) {
                llActionButtons.setVisibility(View.GONE);
            }
            holder.btnAccept.setVisibility(View.GONE);
            holder.btnReject.setVisibility(View.GONE);
            holder.btnJoinCall.setVisibility(View.GONE);
            holder.btnDone.setVisibility(View.GONE);
            holder.btnRate.setVisibility(View.GONE);
            holder.llJoinRateButtons.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onAppointmentClick(appointment);
            }
        });
    }

    @Override
    public int getItemCount() {
        return appointments != null ? appointments.size() : 0;
    }

    public void updateAppointments(List<Appointment> newAppointments) {
        this.appointments = newAppointments;
        notifyDataSetChanged();
    }
    
    private boolean isAppointmentJoinable(Appointment appointment) {
        Calendar now = Calendar.getInstance();
        java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String today = dateFormat.format(now.getTime());
        
        // Check if appointment is today
        if (!appointment.getDate().equals(today)) {
            return false; // Not today, can't join yet
        }
        
        try {
            String[] timeParts = appointment.getTime().split(":");
            int hour = Integer.parseInt(timeParts[0]);
            int minute = Integer.parseInt(timeParts[1]);
            
            Calendar appointmentTime = Calendar.getInstance();
            appointmentTime.set(Calendar.HOUR_OF_DAY, hour);
            appointmentTime.set(Calendar.MINUTE, minute);
            appointmentTime.set(Calendar.SECOND, 0);
            
            // Allow joining 10 minutes before appointment time
            appointmentTime.add(Calendar.MINUTE, -10);
            
            return now.after(appointmentTime) || now.equals(appointmentTime);
        } catch (Exception e) {
            return false;
        }
    }
    
    private boolean isAppointmentTimePassed(Appointment appointment) {
        try {
            Calendar now = Calendar.getInstance();
            java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            String today = dateFormat.format(now.getTime());
            
            // Check if appointment date is today or in the past
            if (appointment.getDate().compareTo(today) > 0) {
                return false; // Future date
            }
            
            // If it's today, check if time has passed
            if (appointment.getDate().equals(today)) {
                String[] timeParts = appointment.getTime().split(":");
                int hour = Integer.parseInt(timeParts[0]);
                int minute = Integer.parseInt(timeParts[1]);
                
                Calendar appointmentTime = Calendar.getInstance();
                appointmentTime.set(Calendar.HOUR_OF_DAY, hour);
                appointmentTime.set(Calendar.MINUTE, minute);
                appointmentTime.set(Calendar.SECOND, 0);
                
                return now.after(appointmentTime) || now.equals(appointmentTime);
            }
            
            // Past date - time has passed
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static class AppointmentViewHolder extends RecyclerView.ViewHolder {
        TextView tvDoctorName;
        TextView tvSpecialty;
        TextView tvDate;
        TextView tvTime;
        TextView tvStatus;
        MaterialButton btnAccept;
        MaterialButton btnReject;
        MaterialButton btnJoinCall;
        MaterialButton btnDone;
        MaterialButton btnRate;
        LinearLayout llJoinRateButtons;

        public AppointmentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDoctorName = itemView.findViewById(R.id.tvDoctorName);
            tvSpecialty = itemView.findViewById(R.id.tvSpecialty);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            btnAccept = itemView.findViewById(R.id.btnAccept);
            btnReject = itemView.findViewById(R.id.btnReject);
            btnJoinCall = itemView.findViewById(R.id.btnJoinCall);
            btnDone = itemView.findViewById(R.id.btnDone);
            btnRate = itemView.findViewById(R.id.btnRate);
            llJoinRateButtons = itemView.findViewById(R.id.llJoinRateButtons);
        }
    }
}


