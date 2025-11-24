package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.smdproject2.fragments.AppointmentsFragment;
import com.example.smdproject2.fragments.DoctorsFragment;
import com.example.smdproject2.fragments.HomeFragment;
import com.example.smdproject2.fragments.MessageFragment;
import com.example.smdproject2.fragments.ProfileFragment;
import com.example.smdproject2.fragments.StatsFragment;
import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.DocumentSnapshot;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNavigation;
    private FragmentManager fragmentManager;
    private FirebaseAuthService authService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        authService = FirebaseAuthService.getInstance();
        FirestoreService firestoreService = FirestoreService.getInstance();

        // Check if logged in
        if (!authService.isUserLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Check userType and route accordingly
        String userId = authService.getCurrentUser().getUid();
        firestoreService.getUser(userId, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                DocumentSnapshot doc = task.getResult();
                String userType = doc.getString("userType");
                if (userType == null) {
                    userType = "patient"; // Default to patient
                }

                if ("doctor".equals(userType)) {
                    // Check doctor verification status before routing
                    firestoreService.getDoctorByUserId(userId, doctorTask -> {
                        if (doctorTask.isSuccessful() && doctorTask.getResult() != null && doctorTask.getResult().exists()) {
                            DocumentSnapshot doctorDoc = doctorTask.getResult();
                            Doctor doctor = doctorDoc.toObject(Doctor.class);
                            if (doctor != null) {
                                String status = doctor.getVerificationStatus();
                                Intent intent;
                                switch (status) {
                                    case "pending":
                                        intent = new Intent(this, WaitingActivity.class);
                                        break;
                                    case "accepted":
                                        intent = new Intent(this, DoctorMainActivity.class);
                                        break;
                                    case "rejected":
                                        intent = new Intent(this, DoctorRegistrationActivity.class);
                                        break;
                                    default:
                                        intent = new Intent(this, DoctorRegistrationActivity.class);
                                        break;
                                }
                                startActivity(intent);
                                finish();
                            } else {
                                // Doctor object is null, go to registration
                                Intent intent = new Intent(this, DoctorRegistrationActivity.class);
                                startActivity(intent);
                                finish();
                            }
                        } else {
                            // Doctor document doesn't exist, go to registration
                            Intent intent = new Intent(this, DoctorRegistrationActivity.class);
                            startActivity(intent);
                            finish();
                        }
                    });
                    return;
                } else if ("admin".equals(userType)) {
                    // Route to admin dashboard immediately (no delay, but check happens before UI loads)
                    Intent intent = new Intent(this, AdminDashboardActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return;
                }
                // Continue with patient flow (existing MainActivity)
                initializePatientUI(savedInstanceState);
            } else {
                // If user document doesn't exist, default to patient
                initializePatientUI(savedInstanceState);
            }
        });
    }

    private void initializePatientUI(Bundle savedInstanceState) {
        fragmentManager = getSupportFragmentManager();
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Set default fragment
        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
            bottomNavigation.setSelectedItemId(R.id.nav_home);
        }

        // Handle bottom navigation item selection
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            Fragment fragment = null;

            if (itemId == R.id.nav_home) {
                fragment = new HomeFragment();
            } else if (itemId == R.id.nav_doctors) {
                fragment = new DoctorsFragment();
            } else if (itemId == R.id.nav_appointments) {
                fragment = new AppointmentsFragment();
            } else if (itemId == R.id.nav_message) {
                fragment = new MessageFragment();
            } else if (itemId == R.id.nav_stats) {
                fragment = new StatsFragment();
            }

            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }
            return false;
        });
    }

    private void loadFragment(Fragment fragment) {
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.replace(R.id.fragmentContainer, fragment);
        transaction.commit();
    }

    public void switchToFragment(int tabIndex) {
        Fragment fragment = null;
        int menuItemId = R.id.nav_home;

        switch (tabIndex) {
            case 0:
                fragment = new HomeFragment();
                menuItemId = R.id.nav_home;
                break;
            case 1:
                fragment = new DoctorsFragment();
                menuItemId = R.id.nav_doctors;
                break;
            case 2:
                fragment = new AppointmentsFragment();
                menuItemId = R.id.nav_appointments;
                break;
            case 3:
                fragment = new MessageFragment();
                menuItemId = R.id.nav_message;
                break;
            case 4:
                fragment = new StatsFragment();
                menuItemId = R.id.nav_stats;
                break;
        }

        if (fragment != null) {
            bottomNavigation.setSelectedItemId(menuItemId);
            loadFragment(fragment);
        }
    }

    public void navigateToProfile() {
        switchToFragment(4); // Profile is at index 4 (Stats tab - we'll use it for profile)
        // Actually, let's add profile to the navigation. For now, let's use a different approach
        // We'll add profile as a separate method
    }

}
