package com.example.smdproject2.fragments;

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

public class MessageFragment extends Fragment {
    private RecyclerView rvChats;
    private ProgressBar progressBar;
    private TextView tvNoChats;
    private ChatListAdapter adapter;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;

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

        FirebaseUser user = authService.getCurrentUser();
        adapter = new ChatListAdapter(new ArrayList<>(), chat -> {
            android.content.Intent intent = new android.content.Intent(getContext(), ChatActivity.class);
            intent.putExtra("chatId", chat.getChatId());
            startActivity(intent);
        }, user != null ? user.getUid() : "", false);

        rvChats.setLayoutManager(new LinearLayoutManager(getContext()));
        rvChats.setAdapter(adapter);

        loadChats();
    }

    private void loadChats() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoChats.setVisibility(View.GONE);

        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;

        String userId = user.getUid();

        // Load chats where patientId == userId (for patients)
        firestoreService.getChatsByPatientId(userId, task -> {
            progressBar.setVisibility(View.GONE);
            handleChatsResult(task);
        });
    }

    private void handleChatsResult(com.google.android.gms.tasks.Task<QuerySnapshot> task) {
        if (task.isSuccessful() && task.getResult() != null) {
            List<Chat> chats = new ArrayList<>();
            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                Chat chat = doc.toObject(Chat.class);
                if (chat != null) {
                    chat.setChatId(doc.getId());
                    chats.add(chat);
                }
            }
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
            tvNoChats.setText("No chats to load");
            rvChats.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        loadChats();
    }
}


