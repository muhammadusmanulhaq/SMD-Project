package com.example.smdproject2.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.smdproject2.R;
import com.example.smdproject2.models.Appointment;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class RatingDialog extends Dialog {
    private Appointment appointment;
    private FirestoreService firestoreService;
    private OnRatingSubmittedListener listener;
    
    public interface OnRatingSubmittedListener {
        void onRatingSubmitted();
    }
    
    public RatingDialog(@NonNull Context context, Appointment appointment, OnRatingSubmittedListener listener) {
        super(context);
        this.appointment = appointment;
        this.firestoreService = FirestoreService.getInstance();
        this.listener = listener;
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_rating);
        
        RatingBar ratingBar = findViewById(R.id.ratingBar);
        MaterialButton btnCancel = findViewById(R.id.btnCancel);
        MaterialButton btnSubmit = findViewById(R.id.btnSubmit);
        
        btnCancel.setOnClickListener(v -> dismiss());
        
        btnSubmit.setOnClickListener(v -> {
            float rating = ratingBar.getRating();
            
            if (rating < 1) {
                Toast.makeText(getContext(), "Please select a rating", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Submit rating (no comment)
            submitRating((double) rating, "");
        });
    }
    
    private void submitRating(double rating, String comment) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || appointment == null) {
            dismiss();
            return;
        }
        
        String patientId = appointment.getPatientId();
        String patientName = appointment.getPatientName();
        String doctorId = appointment.getDoctorId();
        
        firestoreService.createReview(
            appointment.getAppointmentId(),
            doctorId,
            patientId,
            patientName != null ? patientName : "Patient",
            rating,
            comment,
            task -> {
                if (task.isSuccessful()) {
                    // Update doctor's rating
                    firestoreService.updateDoctorRating(doctorId, updateTask -> {
                        if (updateTask.isSuccessful()) {
                            Toast.makeText(getContext(), "Thank you for your feedback!", Toast.LENGTH_SHORT).show();
                            if (listener != null) {
                                listener.onRatingSubmitted();
                            }
                            dismiss();
                        } else {
                            Toast.makeText(getContext(), "Rating saved, but error updating doctor rating", Toast.LENGTH_SHORT).show();
                            dismiss();
                        }
                    });
                } else {
                    Toast.makeText(getContext(), "Error submitting rating: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        );
    }
}

