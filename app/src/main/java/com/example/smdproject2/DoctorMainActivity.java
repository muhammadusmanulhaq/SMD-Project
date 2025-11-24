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

import com.example.smdproject2.fragments.DoctorDashboardFragment;
import com.example.smdproject2.fragments.DoctorAppointmentsFragment;
import com.example.smdproject2.fragments.ChatListFragment;
import com.example.smdproject2.fragments.ProfileFragment;
import com.example.smdproject2.services.FirebaseAuthService;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class DoctorMainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNavigation;
    private FragmentManager fragmentManager;
    private FirebaseAuthService authService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_main);

        authService = FirebaseAuthService.getInstance();

        // Check if logged in
        if (!authService.isUserLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        fragmentManager = getSupportFragmentManager();
        bottomNavigation = findViewById(R.id.bottom_navigation);

        // Set default fragment
        if (savedInstanceState == null) {
            loadFragment(new DoctorDashboardFragment());
            bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        }

        // Handle bottom navigation item selection
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            Fragment fragment = null;

            if (itemId == R.id.nav_dashboard) {
                fragment = new DoctorDashboardFragment();
            } else if (itemId == R.id.nav_appointments) {
                fragment = new DoctorAppointmentsFragment();
            } else if (itemId == R.id.nav_chats) {
                fragment = new ChatListFragment();
            } else if (itemId == R.id.nav_profile) {
                fragment = new ProfileFragment();
            }

            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }
            return false;
        });
        
        // Handle back button press
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Fragment currentFragment = fragmentManager.findFragmentById(R.id.fragment_container);
                if (currentFragment instanceof DoctorDashboardFragment) {
                    finish(); // Exit app
                } else {
                    bottomNavigation.setSelectedItemId(R.id.nav_dashboard); // Go to Dashboard tab
                }
            }
        });
    }

    private void loadFragment(Fragment fragment) {
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.replace(R.id.fragment_container, fragment);
        transaction.commit();
    }

}

