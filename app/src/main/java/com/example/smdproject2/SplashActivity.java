package com.example.smdproject2;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smdproject2.services.FirebaseAuthService;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 2000; // 2 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        
        // Show splash screen, then redirect to onboarding
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            SharedPreferences prefs = getSharedPreferences("MyHealthPrefs", MODE_PRIVATE);
            if (OnboardingActivity.isOnboardingShown(prefs)) {
                FirebaseAuthService.getInstance().checkAuthAndRedirect(this);
            } else {
                Intent intent = new Intent(this, OnboardingActivity.class);
                startActivity(intent);
                finish();
            }
        }, SPLASH_DURATION);
    }
}

