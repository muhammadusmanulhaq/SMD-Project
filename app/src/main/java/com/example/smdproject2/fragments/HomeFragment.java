package com.example.smdproject2.fragments;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.MainActivity;
import com.example.smdproject2.R;
import com.example.smdproject2.adapters.AppointmentAdapter;
import com.example.smdproject2.models.Appointment;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {
    private RecyclerView rvAppointments;
    private AppointmentAdapter adapter;
    private TextView tvWelcome, tvNoAppointments, tvNotificationBadge;
    private MaterialButton btnFindDoctor, btnMyAppointments;
    private ImageView ivBell;
    private View ivProfile;
    private TextView tvProfileInitial;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private List<Appointment> upcomingAppointments = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        tvWelcome = view.findViewById(R.id.tvWelcome);
        tvNoAppointments = view.findViewById(R.id.tvNoAppointments);
        rvAppointments = view.findViewById(R.id.rvAppointments);
        btnFindDoctor = view.findViewById(R.id.btnFindDoctor);
        btnMyAppointments = view.findViewById(R.id.btnMyAppointments);
        ivBell = view.findViewById(R.id.ivBell);
        tvNotificationBadge = view.findViewById(R.id.tvNotificationBadge);
        ivProfile = view.findViewById(R.id.ivProfile);
        tvProfileInitial = view.findViewById(R.id.tvProfileInitial);

        adapter = new AppointmentAdapter(new ArrayList<>());
        rvAppointments.setLayoutManager(new LinearLayoutManager(getContext()));
        rvAppointments.setAdapter(adapter);

        loadUserName();
        loadUpcomingAppointments();
        setupClickListeners();
    }

    private void setupClickListeners() {
        btnFindDoctor.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchToFragment(1); // Doctors tab
            }
        });

        btnMyAppointments.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchToFragment(2); // Appointments tab
            }
        });

        ivBell.setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), com.example.smdproject2.NotificationsActivity.class);
            startActivity(intent);
        });
        
        loadUnreadNotificationCount();
    }

    private void loadUnreadNotificationCount() {
        if (authService.getCurrentUser() == null) return;
        
        firestoreService.getUnreadNotificationCount(authService.getCurrentUser().getUid(), task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                int count = task.getResult().size();
                if (count > 0) {
                    tvNotificationBadge.setText(String.valueOf(count));
                    tvNotificationBadge.setVisibility(View.VISIBLE);
                } else {
                    tvNotificationBadge.setVisibility(View.GONE);
                }
            } else {
                // Error loading notifications, hide badge
                tvNotificationBadge.setVisibility(View.GONE);
            }
        });

        ivProfile.setOnClickListener(v -> {
            // Navigate to ProfileFragment
            if (getActivity() instanceof MainActivity) {
                MainActivity mainActivity = (MainActivity) getActivity();
                mainActivity.getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragmentContainer, new ProfileFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });
    }

    private void loadUserName() {
        String userId = authService.getCurrentUser().getUid();
        firestoreService.getUser(userId, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                DocumentSnapshot doc = task.getResult();
                String name = doc.getString("name");
                if (name != null && !name.isEmpty()) {
                    tvWelcome.setText("Welcome, " + name + "!");
                    // Set profile initial
                    tvProfileInitial.setText(String.valueOf(name.charAt(0)).toUpperCase());
                } else {
                    tvWelcome.setText("Welcome!");
                    tvProfileInitial.setText("U");
                }
            } else {
                tvWelcome.setText("Welcome!");
                tvProfileInitial.setText("U");
            }
        });
    }

    private void loadUpcomingAppointments() {
        String userId = authService.getCurrentUser().getUid();
        // Use getPatientAppointments instead of getUpcomingAppointments
        // Pass null for status to get all appointments, then filter in memory
        firestoreService.getPatientAppointments(userId, null, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                List<Appointment> allAppointments = new ArrayList<>();
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    Appointment appointment = doc.toObject(Appointment.class);
                    if (appointment != null) {
                        appointment.setAppointmentId(doc.getId());
                        allAppointments.add(appointment);
                    }
                }

                upcomingAppointments = filterAndSortAppointments(allAppointments);

                adapter.updateAppointments(upcomingAppointments);
                if (upcomingAppointments.isEmpty()) {
                    tvNoAppointments.setVisibility(View.VISIBLE);
                    rvAppointments.setVisibility(View.GONE);
                } else {
                    tvNoAppointments.setVisibility(View.GONE);
                    rvAppointments.setVisibility(View.VISIBLE);
                }
            } else {
                tvNoAppointments.setVisibility(View.VISIBLE);
                tvNoAppointments.setText("Error loading appointments");
                rvAppointments.setVisibility(View.GONE);
            }
        });
    }

    private List<Appointment> filterAndSortAppointments(List<Appointment> appointments) {
        List<Appointment> filtered = new ArrayList<>();
        Calendar now = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (Appointment appt : appointments) {
            // Show accepted appointments that haven't passed
            if ("accepted".equals(appt.getStatus())) {
                try {
                    // Parse date
                    Date apptDate = dateFormat.parse(appt.getDate());
                    if (apptDate == null) continue;
                    
                    // Parse time string (format: "HH:mm")
                    String[] timeParts = appt.getTime().split(":");
                    if (timeParts.length != 2) continue;
                    
                    int hour = Integer.parseInt(timeParts[0]);
                    int minute = Integer.parseInt(timeParts[1]);
                    
                    // Create calendar for appointment date and time combined
                    Calendar apptDateTime = Calendar.getInstance();
                    apptDateTime.setTime(apptDate);
                    apptDateTime.set(Calendar.HOUR_OF_DAY, hour);
                    apptDateTime.set(Calendar.MINUTE, minute);
                    apptDateTime.set(Calendar.SECOND, 0);
                    apptDateTime.set(Calendar.MILLISECOND, 0);

                    // Check if appointment is in the future
                    if (apptDateTime.after(now) || apptDateTime.equals(now)) {
                        filtered.add(appt);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        Collections.sort(filtered, (a1, a2) -> {
            int dateComparison = a1.getDate().compareTo(a2.getDate());
            if (dateComparison != 0) {
                return dateComparison;
            }
            return a1.getTime().compareTo(a2.getTime());
        });

        if (filtered.size() > 3) {
            return filtered.subList(0, 3);
        }
        return filtered;
    }

    private void showAppointmentsDialog() {
        if (upcomingAppointments.isEmpty()) {
            new AlertDialog.Builder(getContext())
                    .setTitle("Upcoming Appointments")
                    .setMessage("No upcoming appointments")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        StringBuilder message = new StringBuilder();
        for (Appointment appt : upcomingAppointments) {
            message.append(appt.getDoctorName())
                    .append("\n")
                    .append(appt.getDate())
                    .append(" at ")
                    .append(appt.getTime())
                    .append("\n\n");
        }

        new AlertDialog.Builder(getContext())
                .setTitle("Upcoming Appointments")
                .setMessage(message.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUpcomingAppointments();
        loadUnreadNotificationCount();
    }
}

