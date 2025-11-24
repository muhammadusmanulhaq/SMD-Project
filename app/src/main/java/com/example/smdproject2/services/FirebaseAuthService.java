package com.example.smdproject2.services;

import android.app.Activity;
import android.content.Intent;

import com.example.smdproject2.MainActivity;
import com.example.smdproject2.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

public class FirebaseAuthService {
    private static FirebaseAuthService instance;
    private FirebaseAuth mAuth;

    private FirebaseAuthService() {
        mAuth = FirebaseAuth.getInstance();
    }

    public static synchronized FirebaseAuthService getInstance() {
        if (instance == null) {
            instance = new FirebaseAuthService();
        }
        return instance;
    }

    public FirebaseAuth getAuth() {
        return mAuth;
    }

    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }

    public boolean isUserLoggedIn() {
        return mAuth.getCurrentUser() != null;
    }

    public void signOut() {
        mAuth.signOut();
    }

    public void checkAuthAndRedirect(Activity activity) {
        if (isUserLoggedIn()) {
            // Check userType and route accordingly
            String userId = getCurrentUser().getUid();
            FirestoreService.getInstance().getUser(userId, task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    DocumentSnapshot doc = task.getResult();
                    String userType = doc.getString("userType");
                    if (userType == null) {
                        userType = "patient"; // Default to patient
                    }

                    Intent intent;
                    if ("doctor".equals(userType)) {
                        // Check doctor verification status before routing
                        FirestoreService.getInstance().getDoctorByUserId(userId, doctorTask -> {
                            Intent doctorIntent;
                            if (doctorTask.isSuccessful() && doctorTask.getResult() != null && doctorTask.getResult().exists()) {
                                com.google.firebase.firestore.DocumentSnapshot doctorDoc = doctorTask.getResult();
                                com.example.smdproject2.models.Doctor doctor = doctorDoc.toObject(com.example.smdproject2.models.Doctor.class);
                                if (doctor != null) {
                                    String status = doctor.getVerificationStatus();
                                    switch (status) {
                                        case "pending":
                                            doctorIntent = new Intent(activity, com.example.smdproject2.WaitingActivity.class);
                                            break;
                                        case "accepted":
                                            doctorIntent = new Intent(activity, com.example.smdproject2.DoctorMainActivity.class);
                                            break;
                                        case "rejected":
                                            doctorIntent = new Intent(activity, com.example.smdproject2.DoctorRegistrationActivity.class);
                                            break;
                                        default:
                                            doctorIntent = new Intent(activity, com.example.smdproject2.DoctorRegistrationActivity.class);
                                            break;
                                    }
                                } else {
                                    doctorIntent = new Intent(activity, com.example.smdproject2.DoctorRegistrationActivity.class);
                                }
                            } else {
                                // Doctor document doesn't exist, go to registration
                                doctorIntent = new Intent(activity, com.example.smdproject2.DoctorRegistrationActivity.class);
                            }
                            doctorIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            activity.startActivity(doctorIntent);
                            activity.finish();
                        });
                        return; // Exit early, routing will happen in callback
                    } else if ("admin".equals(userType)) {
                        // Direct redirect to admin dashboard without showing MainActivity
                        intent = new Intent(activity, com.example.smdproject2.AdminDashboardActivity.class);
                    } else {
                        intent = new Intent(activity, MainActivity.class);
                    }
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                    activity.finish();
                } else {
                    // Default to MainActivity if user document not found
                    Intent intent = new Intent(activity, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                    activity.finish();
                }
            });
        } else {
            Intent intent = new Intent(activity, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            activity.finish();
        }
    }
}

