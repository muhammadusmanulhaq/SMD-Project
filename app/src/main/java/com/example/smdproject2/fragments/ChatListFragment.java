package com.example.smdproject2.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.ChatActivity;
import com.example.smdproject2.R;
import com.example.smdproject2.adapters.ChatListAdapter;
import com.example.smdproject2.models.Chat;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class ChatListFragment extends Fragment {
    private RecyclerView rvChats;
    private ProgressBar progressBar;
    private TextView tvNoChats;
    private ChatListAdapter adapter;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private boolean isDoctorView = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        rvChats = view.findViewById(R.id.rvChats);
        progressBar = view.findViewById(R.id.progressBar);
        tvNoChats = view.findViewById(R.id.tvNoChats);
        TextView tvChatHeader = view.findViewById(R.id.tvChatHeader);
        if (tvChatHeader != null) {
            tvChatHeader.setText("Chat");
        }

        rvChats.setLayoutManager(new LinearLayoutManager(getContext()));

        // Initialize adapter first (will update user type later)
        FirebaseUser user = authService.getCurrentUser();
        adapter = new ChatListAdapter(new ArrayList<>(), chat -> {
            Intent intent = new Intent(getContext(), ChatActivity.class);
            intent.putExtra("chatId", chat.getChatId());
            startActivity(intent);
        }, user != null ? user.getUid() : "", false);
        rvChats.setAdapter(adapter);

        // Determine if this is doctor view or patient view
        if (user != null) {
            firestoreService.getUser(user.getUid(), task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    String userType = task.getResult().getString("userType");
                    isDoctorView = "doctor".equals(userType);
                    
                    // Update adapter with correct user type
                    if (adapter != null) {
                        adapter.updateUserType(isDoctorView);
                    }
                    
                    loadChats();
                }
            });
        }
    }

    private void loadChats() {
        if (adapter == null) return; // Adapter must be initialized
        
        progressBar.setVisibility(View.VISIBLE);
        tvNoChats.setVisibility(View.GONE);

        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;

        String userId = user.getUid();

        if (isDoctorView) {
            // For doctors, we need to get the doctor document first to get the doctorId
            // The doctorId in chats collection is the doctor document ID, not userId
            firestoreService.getDoctorByUserId(userId, doctorTask -> {
                if (doctorTask.isSuccessful() && doctorTask.getResult() != null && doctorTask.getResult().exists()) {
                    String doctorDocId = doctorTask.getResult().getId();
                    // Load chats where doctorId == doctorDocId
                    firestoreService.getChatsByDoctorId(doctorDocId, task -> {
                        progressBar.setVisibility(View.GONE);
                        handleChatsResult(task);
                    });
                } else {
                    progressBar.setVisibility(View.GONE);
                    tvNoChats.setVisibility(View.VISIBLE);
                    tvNoChats.setText("No chats to load");
                    rvChats.setVisibility(View.GONE);
                }
            });
        } else {
            // Load chats where patientId == userId
            firestoreService.getChatsByPatientId(userId, task -> {
                progressBar.setVisibility(View.GONE);
                handleChatsResult(task);
            });
        }
    }

    private void handleChatsResult(com.google.android.gms.tasks.Task<QuerySnapshot> task) {
        if (adapter == null) return; // Safety check
        
        if (task.isSuccessful() && task.getResult() != null) {
            List<Chat> chats = new ArrayList<>();
            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                Chat chat = doc.toObject(Chat.class);
                if (chat != null) {
                    chat.setChatId(doc.getId());
                    chats.add(chat);
                }
            }
            // Sort by lastMessageTime in memory (descending)
            chats.sort((c1, c2) -> {
                com.google.firebase.Timestamp t1 = c1.getLastMessageTime();
                com.google.firebase.Timestamp t2 = c2.getLastMessageTime();
                if (t1 == null && t2 == null) return 0;
                if (t1 == null) return 1;
                if (t2 == null) return -1;
                return t2.compareTo(t1); // Descending
            });
            adapter.updateChats(chats);
            if (chats.isEmpty()) {
                tvNoChats.setVisibility(View.VISIBLE);
                tvNoChats.setText("No chats to load");
                rvChats.setVisibility(View.GONE);
            } else {
                tvNoChats.setVisibility(View.GONE);
                rvChats.setVisibility(View.VISIBLE);
            }
        } else {
            tvNoChats.setVisibility(View.VISIBLE);
            if (task.getException() != null) {
                tvNoChats.setText("Error loading chats: " + task.getException().getMessage());
            } else {
                tvNoChats.setText("No chats to load");
            }
            rvChats.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        loadChats();
    }
}

