package com.example.smdproject2.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.R;
import com.example.smdproject2.models.Chat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ViewHolder> {
    private List<Chat> chats;
    private OnChatClickListener listener;
    private String currentUserId;
    private boolean isDoctorView;

    public interface OnChatClickListener {
        void onChatClick(Chat chat);
    }

    public ChatListAdapter(List<Chat> chats, OnChatClickListener listener, String currentUserId, boolean isDoctorView) {
        this.chats = chats != null ? chats : new ArrayList<>();
        this.listener = listener;
        this.currentUserId = currentUserId;
        this.isDoctorView = isDoctorView;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Chat chat = chats.get(position);
        
        // Determine other party name based on current user type
        // If current user is doctor, show patient name
        // If current user is patient, show doctor name
        String otherPartyName;
        if (isDoctorView) {
            // For doctors, show patient name
            otherPartyName = chat.getPatientName() != null ? chat.getPatientName() : "Patient";
        } else {
            // For patients, show doctor name
            otherPartyName = chat.getDoctorName() != null ? chat.getDoctorName() : "Doctor";
        }
        
        holder.tvName.setText(otherPartyName);
        holder.tvLastMessage.setText(chat.getLastMessage() != null ? chat.getLastMessage() : "No messages yet");
        
        // Format timestamp
        if (chat.getLastMessageTime() != null) {
            Date date = chat.getLastMessageTime().toDate();
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault());
            holder.tvTime.setText(sdf.format(date));
        } else {
            holder.tvTime.setText("");
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onChatClick(chat);
            }
        });
    }

    @Override
    public int getItemCount() {
        return chats.size();
    }

    public void updateChats(List<Chat> newChats) {
        this.chats = newChats != null ? newChats : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void updateUserType(boolean isDoctorView) {
        if (this.isDoctorView != isDoctorView) {
            this.isDoctorView = isDoctorView;
            notifyDataSetChanged(); // Refresh to show correct names
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvLastMessage, tvTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
    }
}

