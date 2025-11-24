package com.example.smdproject2.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.smdproject2.fragments.AppointmentListTabFragment;

public class AppointmentPagerAdapter extends FragmentStateAdapter {
    private boolean isDoctorView;

    public AppointmentPagerAdapter(@NonNull FragmentActivity fragmentActivity, boolean isDoctorView) {
        super(fragmentActivity);
        this.isDoctorView = isDoctorView;
    }

    public AppointmentPagerAdapter(@NonNull Fragment fragment, boolean isDoctorView) {
        super(fragment);
        this.isDoctorView = isDoctorView;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        String status;
        switch (position) {
            case 0:
                status = "accepted"; // Upcoming (first tab)
                break;
            case 1:
                status = "pending"; // Pending (second tab)
                break;
            case 2:
                status = "completed"; // History (third tab)
                break;
            default:
                status = "accepted";
        }
        return AppointmentListTabFragment.newInstance(status, isDoctorView);
    }

    @Override
    public int getItemCount() {
        return 3;
    }

    public void refreshAll() {
        // Refresh all fragments
        notifyDataSetChanged();
    }
}

