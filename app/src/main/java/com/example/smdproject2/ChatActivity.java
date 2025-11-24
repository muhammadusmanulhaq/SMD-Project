package com.example.smdproject2;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smdproject2.adapters.MessageAdapter;
import com.example.smdproject2.dialogs.AppointmentBookingDialog;
import com.example.smdproject2.models.Chat;
import com.example.smdproject2.models.Message;
import com.example.smdproject2.services.FirebaseAuthService;
import com.example.smdproject2.services.FirestoreService;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends AppCompatActivity {
    private RecyclerView rvMessages;
    private EditText etMessage;
    private ImageButton btnSend;
    private TextView tvChatTitle, tvAppointmentInfo;
    private LinearLayout llAppointmentInfo;
    private MaterialButton btnBookAppointment;
    private ProgressBar progressBar;
    private MessageAdapter adapter;
    private FirebaseAuthService authService;
    private FirestoreService firestoreService;
    private String chatId;
    private String doctorId;
    private String doctorName;
    private String doctorSpecialty;
    private double consultationFee;
    private boolean isPatient;
    private Chat currentChat;
    private ListenerRegistration messagesListener;
    private ListenerRegistration chatListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        chatId = getIntent().getStringExtra("chatId");
        doctorId = getIntent().getStringExtra("doctorId");
        doctorName = getIntent().getStringExtra("doctorName");

        authService = FirebaseAuthService.getInstance();
        firestoreService = FirestoreService.getInstance();

        tvChatTitle = findViewById(R.id.tvChatTitle);
        tvAppointmentInfo = findViewById(R.id.tvAppointmentInfo);
        llAppointmentInfo = findViewById(R.id.llAppointmentInfo);
        btnBookAppointment = findViewById(R.id.btnBookAppointment);
        rvMessages = findViewById(R.id.rvMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        progressBar = findViewById(R.id.progressBar);

        adapter = new MessageAdapter(new ArrayList<>(), authService.getCurrentUser().getUid());
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        rvMessages.setAdapter(adapter);

        // Check if user is patient
        FirebaseUser user = authService.getCurrentUser();
        if (user != null) {
            firestoreService.getUser(user.getUid(), userTask -> {
                if (userTask.isSuccessful() && userTask.getResult() != null) {
                    String userType = userTask.getResult().getString("userType");
                    isPatient = !"doctor".equals(userType);
                }
            });
        }

        if (chatId != null) {
            loadChat();
        } else if (doctorId != null) {
            createOrLoadChat();
        } else {
            Toast.makeText(this, "Invalid chat parameters", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnSend.setOnClickListener(v -> sendMessage());
        btnBookAppointment.setOnClickListener(v -> showBookingDialog());
    }

    private void createOrLoadChat() {
        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;

        firestoreService.getUser(user.getUid(), userTask -> {
            if (userTask.isSuccessful() && userTask.getResult() != null) {
                String patientName = userTask.getResult().getString("name");
                if (patientName == null) patientName = "Patient";

                firestoreService.createChat(user.getUid(), patientName, doctorId, doctorName, chatTask -> {
                    if (chatTask.isSuccessful() && chatTask.getResult() != null) {
                        chatId = chatTask.getResult().getId();
                        loadChat();
                    } else {
                        Toast.makeText(this, "Error creating chat", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void loadChat() {
        if (chatId == null) return;

        progressBar.setVisibility(View.VISIBLE);
        firestoreService.getChat(chatId, task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful() && task.getResult() != null) {
                Chat chat = task.getResult().toObject(Chat.class);
                if (chat != null) {
                    chat.setChatId(chatId);
                    currentChat = chat;
                    doctorId = chat.getDoctorId();
                    doctorName = chat.getDoctorName();
                    
                    // Set chat title - show the other party's name
                    FirebaseUser user = authService.getCurrentUser();
                    if (user != null) {
                        // Check user type to determine which name to show
                        firestoreService.getUser(user.getUid(), userTask -> {
                            if (userTask.isSuccessful() && userTask.getResult() != null) {
                                String userType = userTask.getResult().getString("userType");
                                String otherPartyName;
                                if ("doctor".equals(userType)) {
                                    // For doctors, show patient name
                                    otherPartyName = chat.getPatientName() != null ? chat.getPatientName() : "Patient";
                                } else {
                                    // For patients, show doctor name
                                    otherPartyName = chat.getDoctorName() != null ? chat.getDoctorName() : "Doctor";
                                }
                                tvChatTitle.setText(otherPartyName);
                            } else {
                                // Fallback: compare IDs
                                String otherPartyName = user.getUid().equals(chat.getPatientId()) 
                                    ? (chat.getDoctorName() != null ? chat.getDoctorName() : "Doctor")
                                    : (chat.getPatientName() != null ? chat.getPatientName() : "Patient");
                                tvChatTitle.setText(otherPartyName);
                            }
                        });
                    }
                    
                    // Load doctor details for consultation fee
                    if (doctorId != null) {
                        firestoreService.getDoctor(doctorId, doctorTask -> {
                            if (doctorTask.isSuccessful() && doctorTask.getResult() != null) {
                                com.example.smdproject2.models.Doctor doctor = doctorTask.getResult().toObject(com.example.smdproject2.models.Doctor.class);
                                if (doctor != null) {
                                    consultationFee = doctor.getConsultationFee();
                                    doctorSpecialty = doctor.getSpecialtyString();
                                }
                            }
                        });
                    }
                    
                    // Setup real-time chat listener
                    setupChatListener(chat);
                    updateAppointmentUI(chat);
                }
                setupMessagesListener();
            } else {
                Toast.makeText(this, "Error loading chat", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupChatListener(Chat chat) {
        chatListener = firestoreService.getChatRealtimeListener(chatId, (snapshot, error) -> {
            if (snapshot != null && snapshot.exists()) {
                Chat updatedChat = snapshot.toObject(Chat.class);
                if (updatedChat != null) {
                    updateAppointmentUI(updatedChat);
                }
            }
        });
    }

    private void updateAppointmentUI(Chat chat) {
        if (chat.isHasAppointment() && chat.getAppointmentId() != null) {
            // Load appointment details to check if it's upcoming
            firestoreService.getAppointment(chat.getAppointmentId(), appointmentTask -> {
                if (appointmentTask.isSuccessful() && appointmentTask.getResult() != null) {
                    com.example.smdproject2.models.Appointment appointment = appointmentTask.getResult().toObject(com.example.smdproject2.models.Appointment.class);
                    if (appointment != null) {
                        String status = appointment.getStatus();
                        
                        // Only show appointment info if it's upcoming (accepted/pending and not past)
                        boolean isUpcoming = isAppointmentUpcoming(appointment);
                        
                        if (isUpcoming && ("accepted".equals(status) || "pending".equals(status))) {
                            // Show appointment info, hide book button
                            llAppointmentInfo.setVisibility(View.VISIBLE);
                            btnBookAppointment.setVisibility(View.GONE);
                            
                            String info = String.format("Appointment: %s at %s (%s)", 
                                appointment.getDate(), appointment.getTime(), status);
                            tvAppointmentInfo.setText(info);
                        } else {
                            // Hide appointment info if completed/past/rejected
                            llAppointmentInfo.setVisibility(View.GONE);
                            btnBookAppointment.setVisibility(isPatient ? View.VISIBLE : View.GONE);
                        }
                    } else {
                        // Appointment not found, hide info
                        llAppointmentInfo.setVisibility(View.GONE);
                        btnBookAppointment.setVisibility(isPatient ? View.VISIBLE : View.GONE);
                    }
                } else {
                    // Error loading appointment, hide info
                    llAppointmentInfo.setVisibility(View.GONE);
                    btnBookAppointment.setVisibility(isPatient ? View.VISIBLE : View.GONE);
                }
            });
        } else {
            // Hide appointment info, show book button (only for patients)
            llAppointmentInfo.setVisibility(View.GONE);
            btnBookAppointment.setVisibility(isPatient ? View.VISIBLE : View.GONE);
        }
    }
    
    private boolean isAppointmentUpcoming(com.example.smdproject2.models.Appointment appointment) {
        java.util.Calendar now = java.util.Calendar.getInstance();
        java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
        String today = dateFormat.format(now.getTime());
        
        // Check if appointment date is today or in the future
        if (appointment.getDate().compareTo(today) < 0) {
            return false; // Past date
        }
        
        // If it's today, check if time hasn't passed
        if (appointment.getDate().equals(today)) {
            try {
                String[] timeParts = appointment.getTime().split(":");
                int hour = Integer.parseInt(timeParts[0]);
                int minute = Integer.parseInt(timeParts[1]);
                
                java.util.Calendar appointmentTime = java.util.Calendar.getInstance();
                appointmentTime.set(java.util.Calendar.HOUR_OF_DAY, hour);
                appointmentTime.set(java.util.Calendar.MINUTE, minute);
                appointmentTime.set(java.util.Calendar.SECOND, 0);
                
                return now.before(appointmentTime) || now.equals(appointmentTime);
            } catch (Exception e) {
                return true; // If we can't parse time, assume it's upcoming
            }
        }
        
        return true; // Future date
    }

    private void showBookingDialog() {
        if (chatId == null || doctorId == null) {
            Toast.makeText(this, "Chat or doctor information missing", Toast.LENGTH_SHORT).show();
            return;
        }

        AppointmentBookingDialog dialog = AppointmentBookingDialog.newInstance(
            chatId, doctorId, doctorName, doctorSpecialty, consultationFee
        );
        dialog.setOnAppointmentBookedListener(appointmentId -> {
            // Update chat with appointment
            firestoreService.updateChatWithAppointment(chatId, appointmentId, updateTask -> {
                if (updateTask.isSuccessful()) {
                    // Send notification to doctor (this is redundant since it's already sent in createAppointmentFromChat)
                    // Keeping for consistency but the main notification is sent in FirestoreService
                }
            });
        });
        dialog.show(getSupportFragmentManager(), "AppointmentBookingDialog");
    }

    private void setupMessagesListener() {
        if (chatId == null) return;

        messagesListener = firestoreService.getMessagesRealtimeListener(chatId, (snapshot, error) -> {
            if (error != null) {
                return;
            }

            if (snapshot != null) {
                List<Message> messages = new ArrayList<>();
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    Message message = doc.toObject(Message.class);
                    if (message != null) {
                        message.setMessageId(doc.getId());
                        messages.add(message);
                    }
                }
                adapter.updateMessages(messages);
                rvMessages.scrollToPosition(messages.size() - 1);
            }
        });
    }

    private void sendMessage() {
        String messageText = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(messageText) || chatId == null) {
            return;
        }

        FirebaseUser user = authService.getCurrentUser();
        if (user == null) return;

        String senderName = user.getDisplayName();
        if (senderName == null || senderName.isEmpty()) {
            senderName = "User";
        }

        // Determine sender display name before lambda
        final String finalSenderName = senderName;
        String senderDisplayName;
        if (currentChat != null) {
            if (isPatient) {
                senderDisplayName = currentChat.getPatientName() != null ? currentChat.getPatientName() : finalSenderName;
            } else {
                senderDisplayName = currentChat.getDoctorName() != null ? currentChat.getDoctorName() : finalSenderName;
            }
        } else {
            senderDisplayName = finalSenderName;
        }
        final String finalSenderDisplayName = senderDisplayName;
        final String finalMessageText = messageText;

        etMessage.setText("");
        firestoreService.sendMessage(chatId, user.getUid(), senderName, messageText, task -> {
            if (task.isSuccessful() && currentChat != null) {
                // Create notification for recipient
                String recipientId = isPatient ? currentChat.getDoctorId() : currentChat.getPatientId();
                
                String notificationTitle = "New Message";
                String notificationBody = String.format("%s: %s", finalSenderDisplayName, 
                    finalMessageText.length() > 50 ? finalMessageText.substring(0, 50) + "..." : finalMessageText);
                
                firestoreService.createNotification(
                    recipientId, notificationTitle, notificationBody,
                    "message", chatId, null
                );
            } else if (!task.isSuccessful()) {
                Toast.makeText(this, "Error sending message", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (messagesListener != null) {
            messagesListener.remove();
        }
        if (chatListener != null) {
            chatListener.remove();
        }
    }
}

