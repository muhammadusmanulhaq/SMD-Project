package com.example.smdproject2;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.smdproject2.dialogs.RatingDialog;
import com.example.smdproject2.models.Appointment;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseUser;

public class CallActivity extends AppCompatActivity {
    
    private static final int PERMISSION_REQ_ID = 100;
    
    private WebView webView;
    private ProgressBar progressBar;
    private MaterialButton btnDone;
    private String appointmentId;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private boolean hasJoined = false;
    private Appointment currentAppointment;
    private boolean isDoctor = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_call);
        
        appointmentId = getIntent().getStringExtra("appointmentId");
        if (appointmentId == null) {
            Toast.makeText(this, "Appointment ID not provided", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();
        
        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);
        btnDone = findViewById(R.id.btnDone);
        
        btnDone.setOnClickListener(v -> onDoneClicked());
        
        if (checkPermissions()) {
            setupWebView();
            loadAppointmentAndStartCall();
        } else {
            requestPermissions();
        }
        
        // Handle back button press
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack();
                } else {
                    finish();
                }
            }
        });
    }
    
    private boolean checkPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }
    
    private void requestPermissions() {
        ActivityCompat.requestPermissions(this, 
            new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 
            PERMISSION_REQ_ID);
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQ_ID) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            
            if (allGranted) {
                setupWebView();
                loadAppointmentAndStartCall();
            } else {
                Toast.makeText(this, "Camera and microphone permissions required", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
    
    private void setupWebView() {
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setMediaPlaybackRequiresUserGesture(false);
        webSettings.setAllowFileAccess(true);
        webSettings.setAllowContentAccess(true);
        webSettings.setJavaScriptCanOpenWindowsAutomatically(true);
        webSettings.setDatabaseEnabled(true);
        
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                if (!hasJoined && url.contains("whereby.com")) {
                    markUserJoined();
                }
            }
            
            @Override
            public void onReceivedError(android.webkit.WebView view, android.webkit.WebResourceRequest request, android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                runOnUiThread(() -> {
                    Toast.makeText(CallActivity.this, "Error loading video call: " + error.getDescription(), Toast.LENGTH_LONG).show();
                });
            }
        });
        
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> {
                    if (checkPermissions()) {
                        request.grant(request.getResources());
                    } else {
                        request.deny();
                    }
                });
            }
            
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                super.onProgressChanged(view, newProgress);
                if (newProgress < 100) {
                    progressBar.setVisibility(View.VISIBLE);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }
        });
    }
    
    private void loadAppointmentAndStartCall() {
        firestoreService.getAppointment(appointmentId, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                currentAppointment = task.getResult().toObject(Appointment.class);
                if (currentAppointment != null) {
                    // Use Whereby - Fixed room name "my-health"
                    // All users will join the same room: https://whereby.com/my-health
                    String wherebyUrl = "https://whereby.com/my-health";
                    
                    webView.loadUrl(wherebyUrl);
                    
                    FirebaseUser user = authService.getCurrentUser();
                    if (user != null) {
                        firestoreService.getDoctorByUserId(user.getUid(), doctorCheckTask -> {
                            if (doctorCheckTask.isSuccessful() && doctorCheckTask.getResult() != null && doctorCheckTask.getResult().exists()) {
                                String doctorDocId = doctorCheckTask.getResult().getId();
                                isDoctor = currentAppointment.getDoctorId().equals(doctorDocId);
                            }
                            firestoreService.updateAppointmentCallStart(appointmentId, isDoctor, !isDoctor);
                        });
                    }
                } else {
                    Toast.makeText(this, "Error loading appointment", Toast.LENGTH_SHORT).show();
                    finish();
                }
            } else {
                Toast.makeText(this, "Error loading appointment", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }
    
    private void markUserJoined() {
        hasJoined = true;
        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;
        
        firestoreService.getAppointment(appointmentId, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                Appointment appointment = task.getResult().toObject(Appointment.class);
                if (appointment != null) {
                    firestoreService.getDoctorByUserId(user.getUid(), doctorCheckTask -> {
                        if (doctorCheckTask.isSuccessful() && doctorCheckTask.getResult() != null && doctorCheckTask.getResult().exists()) {
                            String doctorDocId = doctorCheckTask.getResult().getId();
                            isDoctor = appointment.getDoctorId().equals(doctorDocId);
                        }
                        firestoreService.updateAppointmentJoinStatus(appointmentId, isDoctor, true);
                        
                        // Show Done button for patients only
                        if (!isDoctor && hasJoined) {
                            btnDone.setVisibility(View.VISIBLE);
                        }
                    });
                }
            }
        });
    }
    
    private void onDoneClicked() {
        if (currentAppointment == null) {
            Toast.makeText(this, "Appointment information not available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Check if appointment time has passed
        if (!isAppointmentTimePassed(currentAppointment)) {
            Toast.makeText(this, "Cannot mark as done before appointment time", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Update appointment status to completed
        firestoreService.updateAppointmentStatus(appointmentId, "completed", task -> {
            if (task.isSuccessful() && currentAppointment != null) {
                // Create notification for doctor
                String notificationTitle = "Appointment Completed";
                String notificationBody = String.format("Your appointment with %s on %s at %s has been completed", 
                    currentAppointment.getPatientName() != null ? currentAppointment.getPatientName() : "Patient",
                    currentAppointment.getDate(),
                    currentAppointment.getTime());
                firestoreService.createNotification(
                    currentAppointment.getDoctorId(), notificationTitle, notificationBody,
                    "appointment_completed", appointmentId, null
                );
                
                // Show rating dialog
                showRatingDialog();
            } else {
                Toast.makeText(this, "Error updating appointment status", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private boolean isAppointmentTimePassed(Appointment appointment) {
        try {
            java.util.Calendar now = java.util.Calendar.getInstance();
            java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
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
                
                java.util.Calendar appointmentTime = java.util.Calendar.getInstance();
                appointmentTime.set(java.util.Calendar.HOUR_OF_DAY, hour);
                appointmentTime.set(java.util.Calendar.MINUTE, minute);
                appointmentTime.set(java.util.Calendar.SECOND, 0);
                
                return now.after(appointmentTime) || now.equals(appointmentTime);
            }
            
            // Past date - time has passed
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    private void showRatingDialog() {
        if (currentAppointment == null) {
            finish();
            return;
        }
        
        RatingDialog ratingDialog = new RatingDialog(this, currentAppointment, () -> {
            // After rating is submitted, finish the activity
            finish();
        });
        ratingDialog.show();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (webView != null) {
            webView.destroy();
        }
        
        FirebaseUser user = authService.getCurrentUser();
        if (user != null && appointmentId != null) {
            firestoreService.getAppointment(appointmentId, task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    Appointment appointment = task.getResult().toObject(Appointment.class);
                    if (appointment != null) {
                        firestoreService.getDoctorByUserId(user.getUid(), doctorCheckTask -> {
                            boolean isDoctor = false;
                            if (doctorCheckTask.isSuccessful() && doctorCheckTask.getResult() != null && doctorCheckTask.getResult().exists()) {
                                String doctorDocId = doctorCheckTask.getResult().getId();
                                isDoctor = appointment.getDoctorId().equals(doctorDocId);
                            }
                            
                            firestoreService.updateAppointmentCallEnd(appointmentId, isDoctor);
                            
                            if (appointment.isPatientJoined() && appointment.isDoctorJoined()) {
                                firestoreService.updateAppointmentStatus(appointmentId, "completed", null);
                            } else {
                                firestoreService.updateAppointmentStatus(appointmentId, "skipped", null);
                            }
                        });
                    }
                }
            });
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) {
            webView.onPause();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }
}
