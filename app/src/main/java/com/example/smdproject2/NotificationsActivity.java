package com.example.smdproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.adapters.NotificationAdapter;
import com.example.smdproject2.models.Notification;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {
    private RecyclerView rvNotifications;
    private ProgressBar progressBar;
    private TextView tvNoNotifications;
    private NotificationAdapter adapter;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        rvNotifications = findViewById(R.id.rvNotifications);
        progressBar = findViewById(R.id.progressBar);
        tvNoNotifications = findViewById(R.id.tvNoNotifications);

        adapter = new NotificationAdapter(new ArrayList<>(), notification -> {
            // Mark as read
            firestoreService.markNotificationAsRead(notification.getNotificationId(), task -> {
                // Navigate based on notification type
                navigateFromNotification(notification);
            });
        });

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(adapter);

        loadNotifications();
    }

    private void loadNotifications() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoNotifications.setVisibility(View.GONE);

        FirebaseUser user = authService.getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        firestoreService.getUserNotifications(user.getUid(), task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful() && task.getResult() != null) {
                List<Notification> notifications = new ArrayList<>();
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    Notification notification = doc.toObject(Notification.class);
                    if (notification != null) {
                        notification.setNotificationId(doc.getId());
                        notifications.add(notification);
                    }
                }
                // Sort by timestamp in memory (descending - newest first)
                notifications.sort((n1, n2) -> {
                    if (n1.getTimestamp() == null && n2.getTimestamp() == null) return 0;
                    if (n1.getTimestamp() == null) return 1;
                    if (n2.getTimestamp() == null) return -1;
                    return n2.getTimestamp().compareTo(n1.getTimestamp());
                });
                adapter.updateNotifications(notifications);
                if (notifications.isEmpty()) {
                    tvNoNotifications.setVisibility(View.VISIBLE);
                    rvNotifications.setVisibility(View.GONE);
                } else {
                    tvNoNotifications.setVisibility(View.GONE);
                    rvNotifications.setVisibility(View.VISIBLE);
                }
            } else {
                tvNoNotifications.setVisibility(View.VISIBLE);
                tvNoNotifications.setText("Error loading notifications");
                rvNotifications.setVisibility(View.GONE);
            }
        });
    }

    private void navigateFromNotification(Notification notification) {
        String type = notification.getType();
        String relatedId = notification.getRelatedId();

        if (relatedId == null) return;

        Intent intent = null;
        switch (type) {
            case "appointment":
                intent = new Intent(this, MainActivity.class);
                intent.putExtra("navigateTo", "appointments");
                break;
            case "message":
                intent = new Intent(this, ChatActivity.class);
                intent.putExtra("chatId", relatedId);
                break;
            case "verification":
                if ("accepted".equals(notification.getBody())) {
                    intent = new Intent(this, DoctorProfileSetupActivity.class);
                }
                break;
        }

        if (intent != null) {
            startActivity(intent);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotifications();
    }
}

