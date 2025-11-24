package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smdproject2.services.FirebaseAuthService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;

public class RegisterActivity extends AppCompatActivity {
    private TextInputLayout tilEmail, tilPassword, tilConfirmPassword;
    private TextInputEditText etEmail, etPassword, etConfirmPassword;
    private RadioGroup rgUserType;
    private RadioButton rbPatient, rbDoctor;
    private MaterialButton btnRegister;
    private ProgressBar progressBar;
    private FirebaseAuthService authService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        authService = FirebaseAuthService.getInstance();

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        rgUserType = findViewById(R.id.rgUserType);
        rbPatient = findViewById(R.id.rbPatient);
        rbDoctor = findViewById(R.id.rbDoctor);
        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);

        btnRegister.setOnClickListener(v -> register());
    }

    private void register() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();
        String userType = getUserType();

        if (validateRegistrationInput(email, password, confirmPassword)) {
            progressBar.setVisibility(View.VISIBLE);
            authService.getAuth().createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            FirebaseUser user = authService.getCurrentUser();
                            if (user != null) {
                                // Create user document in Firestore
                                com.example.smdproject2.services.FirestoreService.getInstance()
                                        .createUser(user.getUid(), "", "", email, userType, createTask -> {
                                            if (createTask.isSuccessful()) {
                                                Toast.makeText(this, "Registration successful", Toast.LENGTH_SHORT).show();
                                                
                                                // Route based on user type
                                                if ("doctor".equals(userType)) {
                                                    // Navigate to doctor registration
                                                    Intent intent = new Intent(this, DoctorRegistrationActivity.class);
                                                    startActivity(intent);
                                                    finish();
                                                } else {
                                                    // Navigate to main activity
                                                    startActivity(new Intent(this, MainActivity.class));
                                                    finish();
                                                }
                                            } else {
                                                Toast.makeText(this, "Registration successful but profile creation failed", Toast.LENGTH_SHORT).show();
                                                startActivity(new Intent(this, MainActivity.class));
                                                finish();
                                            }
                                        });
                            }
                        } else {
                            String errorMessage = getRegistrationErrorMessage(task.getException());
                            Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                        }
                    });
        }
    }

    private String getUserType() {
        int selectedId = rgUserType.getCheckedRadioButtonId();
        if (selectedId == R.id.rbDoctor) {
            return "doctor";
        } else {
            return "patient";
        }
    }

    private boolean validateRegistrationInput(String email, String password, String confirmPassword) {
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

        if (TextUtils.isEmpty(confirmPassword)) {
            tilConfirmPassword.setError("Please confirm your password");
            valid = false;
        } else if (!password.equals(confirmPassword)) {
            tilConfirmPassword.setError("Passwords do not match");
            valid = false;
        } else {
            tilConfirmPassword.setError(null);
        }

        return valid;
    }

    private String getRegistrationErrorMessage(Exception exception) {
        if (exception instanceof com.google.firebase.auth.FirebaseAuthException) {
            com.google.firebase.auth.FirebaseAuthException authException = (com.google.firebase.auth.FirebaseAuthException) exception;
            String errorCode = authException.getErrorCode();
            
            switch (errorCode) {
                case "ERROR_INVALID_EMAIL":
                    return "Invalid email address. Please check your email.";
                case "ERROR_EMAIL_ALREADY_IN_USE":
                    return "This email is already registered. Please login instead.";
                case "ERROR_WEAK_PASSWORD":
                    return "Password is too weak. Please use at least 6 characters.";
                case "ERROR_OPERATION_NOT_ALLOWED":
                    return "Email/password registration is not enabled. Please contact support.";
                default:
                    return "Registration failed: " + exception.getMessage();
            }
        }
        return "Registration failed: " + (exception != null ? exception.getMessage() : "Unknown error");
    }
}

