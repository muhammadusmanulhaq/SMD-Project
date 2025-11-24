package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smdproject2.services.FirebaseAuthService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {
    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin, btnRegister;
    private ProgressBar progressBar;
    private FirebaseAuthService authService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authService = FirebaseAuthService.getInstance();

        // Check if already logged in
        if (authService.isUserLoggedIn()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);

        btnLogin.setOnClickListener(v -> login());
        btnRegister.setOnClickListener(v -> {
            Intent intent = new Intent(this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void login() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (validateInput(email, password)) {
            progressBar.setVisibility(View.VISIBLE);
            authService.getAuth().signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
                            // Route based on user type
                            routeUserToDashboard();
                        } else {
                            String errorMessage = getErrorMessage(task.getException());
                            Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                        }
                    });
        }
    }
    
    private String getErrorMessage(Exception exception) {
        if (exception instanceof FirebaseAuthException) {
            FirebaseAuthException authException = (FirebaseAuthException) exception;
            String errorCode = authException.getErrorCode();
            
            switch (errorCode) {
                case "ERROR_INVALID_EMAIL":
                    return "Invalid email address. Please check your email.";
                case "ERROR_USER_NOT_FOUND":
                    return "No account found with this email. Please register first.";
                case "ERROR_WRONG_PASSWORD":
                    return "Incorrect password. Please try again.";
                case "ERROR_INVALID_CREDENTIAL":
                    return "Invalid email or password. Please check your credentials.";
                case "ERROR_USER_DISABLED":
                    return "This account has been disabled. Please contact support.";
                case "ERROR_TOO_MANY_REQUESTS":
                    return "Too many failed attempts. Please try again later.";
                case "ERROR_OPERATION_NOT_ALLOWED":
                    return "Email/password sign-in is not enabled. Please contact support.";
                default:
                    return "Login failed: " + exception.getMessage();
            }
        }
        return "Login failed: " + (exception != null ? exception.getMessage() : "Unknown error");
    }

    private boolean validateInput(String email, String password) {
        boolean valid = true;

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Email is required");
            valid = false;
        } else {
            tilEmail.setError(null);
        }

        if (TextUtils.isEmpty(password)) {
            tilPassword.setError("Password is required");
            valid = false;
        } else if (password.length() < 6) {
            tilPassword.setError("Password must be at least 6 characters");
            valid = false;
        } else {
            tilPassword.setError(null);
        }

        return valid;
    }

    private void routeUserToDashboard() {
        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;

        com.example.smdproject2.services.FirestoreService.getInstance().getUser(user.getUid(), task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                com.google.firebase.firestore.DocumentSnapshot doc = task.getResult();
                String userType = doc.getString("userType");
                if (userType == null) {
                    userType = "patient";
                }

                Intent intent;
                if ("doctor".equals(userType)) {
                    // Check doctor verification status
                    com.example.smdproject2.services.FirestoreService.getInstance().getDoctorByUserId(user.getUid(), doctorTask -> {
                        if (doctorTask.isSuccessful() && doctorTask.getResult() != null && doctorTask.getResult().exists()) {
                            com.example.smdproject2.models.Doctor doctor = doctorTask.getResult().toObject(com.example.smdproject2.models.Doctor.class);
                            if (doctor != null) {
                                switch (doctor.getVerificationStatus()) {
                                    case "pending":
                                        startActivity(new Intent(this, WaitingActivity.class));
                                        break;
                                    case "accepted":
                                        startActivity(new Intent(this, DoctorMainActivity.class));
                                        break;
                                    case "rejected":
                                        Toast.makeText(this, "Doctor verification rejected: " + doctor.getRejectionReason(), Toast.LENGTH_LONG).show();
                                        startActivity(new Intent(this, DoctorRegistrationActivity.class));
                                        break;
                                    default:
                                        startActivity(new Intent(this, DoctorRegistrationActivity.class));
                                        break;
                                }
                            } else {
                                startActivity(new Intent(this, DoctorRegistrationActivity.class));
                            }
                            finish();
                        } else {
                            startActivity(new Intent(this, DoctorRegistrationActivity.class));
                            finish();
                        }
                    });
                    return;
                } else if ("admin".equals(userType)) {
                    // Direct redirect to admin dashboard
                    intent = new Intent(this, AdminDashboardActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return;
                } else {
                    intent = new Intent(this, MainActivity.class);
                }
                startActivity(intent);
                finish();
            } else {
                // Default to patient if user document not found
                startActivity(new Intent(this, MainActivity.class));
                finish();
            }
        });
    }
}

