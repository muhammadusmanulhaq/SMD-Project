package com.example.smdproject2;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.example.smdproject2.adapters.OnboardingPagerAdapter;
import com.example.smdproject2.services.FirebaseAuthService;

public class OnboardingActivity extends FragmentActivity {
    private TextView tvTerms;
    private RelativeLayout btnGetStarted;
    private ActivityResultLauncher<Intent> termsLauncher;
    private ViewPager2 viewPager;
    private View dot1, dot2, dot3;
    private boolean termsAccepted = false;
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "MyHealthPrefs";
    private static final String KEY_ONBOARDING_SHOWN = "onboarding_shown";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        viewPager = findViewById(R.id.viewPager);
        dot1 = findViewById(R.id.dot1);
        dot2 = findViewById(R.id.dot2);
        dot3 = findViewById(R.id.dot3);
        tvTerms = findViewById(R.id.tvTerms);
        btnGetStarted = findViewById(R.id.btnGetStarted);

        // Setup ActivityResultLauncher for Terms page
        termsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                // When user returns from Terms page, accept the terms
                if (result.getResultCode() == RESULT_OK || result.getResultCode() == RESULT_CANCELED) {
                    termsAccepted = true;
                    updateTermsText();
                    updateGetStartedButton();
                }
            }
        );

        // Setup ViewPager
        OnboardingPagerAdapter adapter = new OnboardingPagerAdapter(this);
        viewPager.setAdapter(adapter);
        
        // Update pagination dots when page changes
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updatePaginationDots(position);
            }
        });

        // Terms click listener - open Terms & Privacy page
        tvTerms.setOnClickListener(v -> {
            Intent intent = new Intent(this, TermsPrivacyActivity.class);
            termsLauncher.launch(intent);
        });

        // Get Started button click listener
        btnGetStarted.setOnClickListener(v -> {
            if (termsAccepted) {
                sharedPreferences.edit().putBoolean(KEY_ONBOARDING_SHOWN, true).apply();
                
                // Navigate to authentication check
                FirebaseAuthService.getInstance().checkAuthAndRedirect(this);
            }
        });

        // Initially disable button
        btnGetStarted.setEnabled(false);
        btnGetStarted.setClickable(false);
        btnGetStarted.setAlpha(0.5f);
        
        // Initialize pagination dots
        updatePaginationDots(0);
    }
    
    private void updatePaginationDots(int position) {
        float density = getResources().getDisplayMetrics().density;
        int size8dp = (int) (8 * density);
        int size24dp = (int) (24 * density);
        
        // Reset all dots to inactive (circular)
        dot1.setBackgroundResource(R.drawable.dot_inactive);
        dot2.setBackgroundResource(R.drawable.dot_inactive);
        dot3.setBackgroundResource(R.drawable.dot_inactive);
        
        // Reset all dot sizes to circular (8dp x 8dp)
        ViewGroup.LayoutParams params1 = dot1.getLayoutParams();
        params1.width = size8dp;
        params1.height = size8dp;
        dot1.setLayoutParams(params1);
        
        ViewGroup.LayoutParams params2 = dot2.getLayoutParams();
        params2.width = size8dp;
        params2.height = size8dp;
        dot2.setLayoutParams(params2);
        
        ViewGroup.LayoutParams params3 = dot3.getLayoutParams();
        params3.width = size8dp;
        params3.height = size8dp;
        dot3.setLayoutParams(params3);
        
        // Set active dot based on position (elongated oval: 24dp x 8dp)
        ViewGroup.LayoutParams activeParams;
        switch (position) {
            case 0:
                dot1.setBackgroundResource(R.drawable.dot_active);
                activeParams = dot1.getLayoutParams();
                activeParams.width = size24dp;
                activeParams.height = size8dp;
                dot1.setLayoutParams(activeParams);
                break;
            case 1:
                dot2.setBackgroundResource(R.drawable.dot_active);
                activeParams = dot2.getLayoutParams();
                activeParams.width = size24dp;
                activeParams.height = size8dp;
                dot2.setLayoutParams(activeParams);
                break;
            case 2:
                dot3.setBackgroundResource(R.drawable.dot_active);
                activeParams = dot3.getLayoutParams();
                activeParams.width = size24dp;
                activeParams.height = size8dp;
                dot3.setLayoutParams(activeParams);
                break;
        }
    }

    private void updateTermsText() {
        if (termsAccepted) {
            tvTerms.setText("Terms & Privacy accepted ✓");
            tvTerms.setTextColor(getResources().getColor(android.R.color.black, getTheme()));
        } else {
            tvTerms.setText("Tap to accept Terms & Privacy");
            tvTerms.setTextColor(getResources().getColor(R.color.medium_gray, getTheme()));
        }
    }

    private void updateGetStartedButton() {
        if (termsAccepted) {
            btnGetStarted.setEnabled(true);
            btnGetStarted.setAlpha(1.0f);
            btnGetStarted.setClickable(true);
        } else {
            btnGetStarted.setEnabled(false);
            btnGetStarted.setAlpha(0.5f);
            btnGetStarted.setClickable(false);
        }
    }

    public static boolean isOnboardingShown(SharedPreferences prefs) {
        return prefs.getBoolean(KEY_ONBOARDING_SHOWN, false);
    }
}

