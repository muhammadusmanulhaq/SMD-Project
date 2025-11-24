package com.example.smdproject2.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.smdproject2.fragments.OnboardingPage1Fragment;
import com.example.smdproject2.fragments.OnboardingPage2Fragment;
import com.example.smdproject2.fragments.OnboardingPage3Fragment;

public class OnboardingPagerAdapter extends FragmentStateAdapter {
    private static final int PAGE_COUNT = 3;

    public OnboardingPagerAdapter(FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new OnboardingPage1Fragment();
            case 1:
                return new OnboardingPage2Fragment();
            case 2:
                return new OnboardingPage3Fragment();
            default:
                return new OnboardingPage1Fragment();
        }
    }

    @Override
    public int getItemCount() {
        return PAGE_COUNT;
    }
}


