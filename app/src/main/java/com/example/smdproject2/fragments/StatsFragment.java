package com.example.smdproject2.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.smdproject2.R;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.tabs.TabLayout;

public class StatsFragment extends Fragment {
    private TabLayout tabLayout;
    private FragmentManager fragmentManager;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        fragmentManager = getChildFragmentManager();
        tabLayout = view.findViewById(R.id.tabLayout);

        // Add tabs
        tabLayout.addTab(tabLayout.newTab().setText("Today"));
        tabLayout.addTab(tabLayout.newTab().setText("Days"));
        tabLayout.addTab(tabLayout.newTab().setText("Weeks"));
        tabLayout.addTab(tabLayout.newTab().setText("Months"));

        // Set default fragment
        if (savedInstanceState == null) {
            loadFragment(new StatsTodayFragment(), 0);
        }

        // Generate sample data on first load (for testing)
        String userId = authService.getCurrentUser().getUid();
        if (userId != null && userId.equals("zkIlKBMu24QnIyyPlpm8RMx6KV72")) {
            firestoreService.generateSampleHealthRecords(userId);
        }

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int position = tab.getPosition();
                Fragment fragment;

                if (position == 0) {
                    fragment = new StatsTodayFragment();
                } else {
                    String period = position == 1 ? "days" : (position == 2 ? "weeks" : "months");
                    fragment = StatsGraphFragment.newInstance(period);
                }

                loadFragment(fragment, position);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void loadFragment(Fragment fragment, int position) {
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.replace(R.id.fragmentContainer, fragment);
        transaction.commit();
    }
}
