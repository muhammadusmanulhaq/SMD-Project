package com.example.smdproject2.services;

import com.example.smdproject2.models.Appointment;
import com.example.smdproject2.models.Chat;
import com.example.smdproject2.models.Doctor;
import com.example.smdproject2.models.HealthRecord;
import com.example.smdproject2.models.Message;
import com.example.smdproject2.models.Notification;
import com.example.smdproject2.models.Review;
import com.example.smdproject2.models.User;
import com.google.firebase.Timestamp;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirestoreService {
    private static FirestoreService instance;
    private FirebaseFirestore db;
    private static final String TAG = "FirestoreService";

    private FirestoreService() {
        db = FirebaseFirestore.getInstance();
    }

    public static synchronized FirestoreService getInstance() {
        if (instance == null) {
            instance = new FirestoreService();
        }
        return instance;
    }

    // User operations
    public void createUser(String userId, String name, String phone, String email, OnCompleteListener<Void> listener) {
        User user = new User(userId, name, phone, email);
        db.collection("users").document(userId).set(user)
                .addOnCompleteListener(listener);
    }

    public void createUser(String userId, String name, String phone, String email, String userType, OnCompleteListener<Void> listener) {
        User user = new User(userId, name, phone, email, userType, com.google.firebase.Timestamp.now());
        db.collection("users").document(userId).set(user)
                .addOnCompleteListener(listener);
    }

    public void getUser(String userId, OnCompleteListener<DocumentSnapshot> listener) {
        db.collection("users").document(userId).get()
                .addOnCompleteListener(listener);
    }

    public void updateUser(String userId, String name, String phone, OnCompleteListener<Void> listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("phone", phone);
        db.collection("users").document(userId).update(updates)
                .addOnCompleteListener(listener);
    }

    // Doctor operations
    public void getAllDoctors(OnCompleteListener<QuerySnapshot> listener) {
        db.collection("doctors").get()
                .addOnCompleteListener(listener);
    }

    public void createDoctor(String userId, Doctor doctor, OnCompleteListener<DocumentReference> listener) {
        db.collection("doctors").add(doctor)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        DocumentReference docRef = task.getResult();
                        String doctorId = docRef.getId();
                        docRef.update("doctorId", doctorId)
                                .addOnCompleteListener(updateTask -> {
                                    if (listener != null) {
                                        listener.onComplete(task);
                                    }
                                });
                    } else {
                        if (listener != null) {
                            listener.onComplete(task);
                        }
                    }
                });
    }

    public void getDoctorByUserId(String userId, OnCompleteListener<DocumentSnapshot> listener) {
        db.collection("doctors")
                .whereEqualTo("userId", userId)
                .limit(1)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                        if (listener != null) {
                            Task<DocumentSnapshot> docTask = Tasks.forResult(doc);
                            listener.onComplete(docTask);
                        }
                    } else {
                        if (listener != null) {
                            Task<DocumentSnapshot> emptyTask = Tasks.forResult(null);
                            listener.onComplete(emptyTask);
                        }
                    }
                });
    }

    public ListenerRegistration getDoctorRealtimeListener(String doctorId, EventListener<DocumentSnapshot> listener) {
        return db.collection("doctors").document(doctorId)
                .addSnapshotListener(listener);
    }

    public void getPendingDoctors(OnCompleteListener<QuerySnapshot> listener) {
        db.collection("doctors")
                .whereEqualTo("verificationStatus", "pending")
                .get()
                .addOnCompleteListener(listener);
    }

    public void getDoctor(String doctorId, OnCompleteListener<DocumentSnapshot> listener) {
        db.collection("doctors").document(doctorId).get()
                .addOnCompleteListener(listener);
    }

    public void verifyDoctor(String doctorId, String status, String verifiedBy, String rejectionReason, OnCompleteListener<Void> listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("verificationStatus", status);
        updates.put("verifiedBy", verifiedBy);
        if ("accepted".equals(status)) {
            updates.put("verifiedAt", Timestamp.now());
            updates.put("rejectionReason", null);
        } else if ("rejected".equals(status)) {
            updates.put("rejectionReason", rejectionReason);
            updates.put("verifiedAt", Timestamp.now());
        }
        db.collection("doctors").document(doctorId).update(updates)
                .addOnCompleteListener(listener);
    }

    public void updateDoctor(String doctorId, Map<String, Object> updates, OnCompleteListener<Void> listener) {
        db.collection("doctors").document(doctorId).update(updates)
                .addOnCompleteListener(listener);
    }

    public void getVerifiedDoctors(OnCompleteListener<QuerySnapshot> listener) {
        db.collection("doctors")
                .whereEqualTo("verificationStatus", "accepted")
                .get()
                .addOnCompleteListener(listener);
    }

    public void getDoctorAppointments(String doctorId, String status, OnCompleteListener<QuerySnapshot> listener) {
        Query query = db.collection("appointments")
                .whereEqualTo("doctorId", doctorId);
        if (status != null) {
            query = query.whereEqualTo("status", status);
        }
        query.get().addOnCompleteListener(listener);
    }

    // Chat operations
    public void getChatsByPatientId(String patientId, OnCompleteListener<QuerySnapshot> listener) {
        db.collection("chats")
                .whereEqualTo("patientId", patientId)
                .get()
                .addOnCompleteListener(listener);
    }

    public void getChatsByDoctorId(String doctorId, OnCompleteListener<QuerySnapshot> listener) {
        db.collection("chats")
                .whereEqualTo("doctorId", doctorId)
                .get()
                .addOnCompleteListener(listener);
    }

    public void getChat(String chatId, OnCompleteListener<DocumentSnapshot> listener) {
        db.collection("chats").document(chatId).get()
                .addOnCompleteListener(listener);
    }

    public void createChat(String patientId, String patientName, String doctorId, String doctorName, OnCompleteListener<DocumentReference> listener) {
        // Check if chat already exists
        db.collection("chats")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("doctorId", doctorId)
                .limit(1)
                .get()
                .addOnCompleteListener(checkTask -> {
                    if (checkTask.isSuccessful() && checkTask.getResult() != null && !checkTask.getResult().isEmpty()) {
                        // Chat exists, return it
                        DocumentSnapshot existingChat = checkTask.getResult().getDocuments().get(0);
                        if (listener != null) {
                            Task<DocumentReference> refTask = Tasks.forResult(existingChat.getReference());
                            listener.onComplete(refTask);
                        }
                    } else {
                        // Create new chat
                        List<String> participants = new ArrayList<>();
                        participants.add(patientId);
                        participants.add(doctorId);
                        
                        Chat chat = new Chat();
                        chat.setPatientId(patientId);
                        chat.setPatientName(patientName);
                        chat.setDoctorId(doctorId);
                        chat.setDoctorName(doctorName);
                        chat.setParticipants(participants);
                        chat.setHasAppointment(false);
                        chat.setCreatedAt(Timestamp.now());
                        chat.setLastMessageTime(Timestamp.now());
                        
                        db.collection("chats").add(chat)
                                .addOnCompleteListener(listener);
                    }
                });
    }

    public void sendMessage(String chatId, String senderId, String senderName, String message, OnCompleteListener<DocumentReference> listener) {
        Message msg = new Message();
        msg.setSenderId(senderId);
        msg.setSenderName(senderName);
        msg.setMessage(message);
        msg.setTimestamp(Timestamp.now());
        msg.setRead(false);
        msg.setType("text");
        
        db.collection("chats").document(chatId)
                .collection("messages").add(msg)
                .addOnCompleteListener(messageTask -> {
                    if (messageTask.isSuccessful()) {
                        // Update chat last message
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("lastMessage", message);
                        updates.put("lastMessageTime", Timestamp.now());
                        updates.put("lastMessageSender", senderId);
                        db.collection("chats").document(chatId).update(updates);
                    }
                    if (listener != null) {
                        listener.onComplete(messageTask);
                    }
                });
    }

    public ListenerRegistration getMessagesRealtimeListener(String chatId, EventListener<QuerySnapshot> listener) {
        return db.collection("chats").document(chatId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener(listener);
    }

    public ListenerRegistration getChatRealtimeListener(String chatId, EventListener<DocumentSnapshot> listener) {
        return db.collection("chats").document(chatId)
                .addSnapshotListener(listener);
    }

    public void createAppointmentFromChat(String patientId, String patientName, String doctorId, String doctorName,
                                          String doctorSpecialty, String date, String time, double consultationFee,
                                          String chatId, OnCompleteListener<DocumentReference> listener) {
        Appointment appointment = new Appointment();
        appointment.setPatientId(patientId);
        appointment.setPatientName(patientName);
        appointment.setDoctorId(doctorId);
        appointment.setDoctorName(doctorName);
        appointment.setDoctorSpecialty(doctorSpecialty);
        appointment.setDate(date);
        appointment.setTime(time);
        appointment.setStatus("pending");
        appointment.setConsultationFee(consultationFee);
        appointment.setChatId(chatId);
        appointment.setCreatedAt(Timestamp.now());
        appointment.setUpdatedAt(Timestamp.now());
        appointment.setPatientJoined(false);
        appointment.setDoctorJoined(false);

        db.collection("appointments").add(appointment)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        String appointmentId = task.getResult().getId();
                        task.getResult().update("appointmentId", appointmentId);
                        
                        // Create notification for doctor about new appointment request
                        String notificationTitle = "New Appointment Request";
                        String notificationBody = String.format("%s requested an appointment on %s at %s", 
                            patientName, date, time);
                        createNotification(doctorId, notificationTitle, notificationBody, "appointment", appointmentId, null);
                    }
                    if (listener != null) {
                        listener.onComplete(task);
                    }
                });
    }

    public void updateChatWithAppointment(String chatId, String appointmentId, OnCompleteListener<Void> listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("hasAppointment", true);
        updates.put("appointmentId", appointmentId);
        db.collection("chats").document(chatId).update(updates)
                .addOnCompleteListener(listener);
    }

    public void getAppointment(String appointmentId, OnCompleteListener<DocumentSnapshot> listener) {
        db.collection("appointments").document(appointmentId).get()
                .addOnCompleteListener(listener);
    }

    public void createNotification(String userId, String title, String body, String type, String relatedId, OnCompleteListener<DocumentReference> listener) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setType(type);
        notification.setRelatedId(relatedId);
        notification.setRead(false);
        notification.setTimestamp(Timestamp.now());

        db.collection("notifications").add(notification)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        String notificationId = task.getResult().getId();
                        task.getResult().update("notificationId", notificationId);
                    }
                    if (listener != null) {
                        listener.onComplete(task);
                    }
                });
    }

    public void getPatientAppointments(String patientId, String status, OnCompleteListener<QuerySnapshot> listener) {
        Query query = db.collection("appointments")
                .whereEqualTo("patientId", patientId);
        if (status != null) {
            query = query.whereEqualTo("status", status);
        }
        query.get().addOnCompleteListener(listener);
    }

    public void updateAppointmentStatus(String appointmentId, String status, OnCompleteListener<Void> listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);
        updates.put("updatedAt", Timestamp.now());
        db.collection("appointments").document(appointmentId).update(updates)
                .addOnCompleteListener(listener);
    }

    public void updateAppointmentCallStart(String appointmentId, boolean isDoctor, boolean isPatient) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("callStartTime", Timestamp.now());
        if (isDoctor) {
            updates.put("doctorJoined", true);
        }
        if (isPatient) {
            updates.put("patientJoined", true);
        }
        db.collection("appointments").document(appointmentId).update(updates);
    }

    public void updateAppointmentJoinStatus(String appointmentId, boolean isDoctor, boolean joined) {
        Map<String, Object> updates = new HashMap<>();
        if (isDoctor) {
            updates.put("doctorJoined", joined);
        } else {
            updates.put("patientJoined", joined);
        }
        db.collection("appointments").document(appointmentId).update(updates);
    }

    public void updateAppointmentCallEnd(String appointmentId, boolean isDoctor) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("callEndTime", Timestamp.now());
        if (isDoctor) {
            updates.put("doctorJoined", false);
        } else {
            updates.put("patientJoined", false);
        }
        db.collection("appointments").document(appointmentId).update(updates);
    }

    public void updateAppointmentMeetingId(String appointmentId, String meetingId, OnCompleteListener<Void> listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("meetingId", meetingId);
        updates.put("updatedAt", Timestamp.now());
        db.collection("appointments").document(appointmentId).update(updates)
                .addOnCompleteListener(listener);
    }

    public void getUserNotifications(String userId, OnCompleteListener<QuerySnapshot> listener) {
        // Remove orderBy to avoid composite index requirement - we'll sort in memory
        db.collection("notifications")
                .whereEqualTo("userId", userId)
                .get()
                .addOnCompleteListener(listener);
    }

    public void markNotificationAsRead(String notificationId, OnCompleteListener<Void> listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("isRead", true);
        db.collection("notifications").document(notificationId).update(updates)
                .addOnCompleteListener(listener);
    }

    public void getUnreadNotificationCount(String userId, OnCompleteListener<QuerySnapshot> listener) {
        db.collection("notifications")
                .whereEqualTo("userId", userId)
                .whereEqualTo("isRead", false)
                .get()
                .addOnCompleteListener(listener);
    }

    public void initializeSampleDoctors(OnCompleteListener<Void> listener) {
        // Check if doctors already exist
        db.collection("doctors").limit(1).get()
                .addOnCompleteListener(checkTask -> {
                    if (checkTask.isSuccessful() && !checkTask.getResult().isEmpty()) {
                        // Doctors already exist, skip initialization
                        if (listener != null) {
                            // Create a successful task
                            Task<Void> successTask = Tasks.forResult((Void) null);
                            listener.onComplete(successTask);
                        }
                        return;
                    }

                    // Add sample doctors sequentially
                    List<Doctor> sampleDoctors = new ArrayList<>();
                    List<String> specialties1 = new ArrayList<>();
                    specialties1.add("Neurology");
                    sampleDoctors.add(new Doctor("", "Dr. Helinda Pham", specialties1, 4.8, 300, ""));
                    
                    List<String> specialties2 = new ArrayList<>();
                    specialties2.add("Cardiology");
                    specialties2.add("Internal Medicine");
                    sampleDoctors.add(new Doctor("", "Dr. Sarah Johnson", specialties2, 4.9, 350, ""));
                    
                    List<String> specialties3 = new ArrayList<>();
                    specialties3.add("Pediatrics");
                    sampleDoctors.add(new Doctor("", "Dr. Michael Chen", specialties3, 4.7, 250, ""));
                    
                    List<String> specialties4 = new ArrayList<>();
                    specialties4.add("Dermatology");
                    specialties4.add("Cosmetic Surgery");
                    sampleDoctors.add(new Doctor("", "Dr. Emily Rodriguez", specialties4, 4.6, 280, ""));
                    
                    List<String> specialties5 = new ArrayList<>();
                    specialties5.add("Orthopedics");
                    specialties5.add("Sports Medicine");
                    sampleDoctors.add(new Doctor("", "Dr. James Wilson", specialties5, 4.8, 320, ""));

                    addDoctorsSequentially(sampleDoctors, 0, listener);
                });
    }

    private void addDoctorsSequentially(List<Doctor> doctors, int index, OnCompleteListener<Void> listener) {
        if (index >= doctors.size()) {
            // All doctors added
            if (listener != null) {
                Task<Void> successTask = Tasks.forResult((Void) null);
                listener.onComplete(successTask);
            }
            return;
        }

        Doctor doctor = doctors.get(index);
        db.collection("doctors").add(doctor)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        // Set doctorId after document creation
                        String doctorId = task.getResult().getId();
                        task.getResult().update("doctorId", doctorId)
                                .addOnCompleteListener(updateTask -> {
                                    // Add next doctor
                                    addDoctorsSequentially(doctors, index + 1, listener);
                                });
                    } else {
                        // Continue anyway, or handle error
                        addDoctorsSequentially(doctors, index + 1, listener);
                    }
                });
    }

    // Appointment operations
    public void createAppointment(String userId, String doctorId, String doctorName, String doctorSpecialty, 
                                  String date, String time, OnCompleteListener<DocumentReference> listener) {
        Appointment appointment = new Appointment();
        appointment.setUserId(userId);
        appointment.setDoctorId(doctorId);
        appointment.setDoctorName(doctorName);
        appointment.setDoctorSpecialty(doctorSpecialty);
        appointment.setDate(date);
        appointment.setTime(time);
        appointment.setStatus("scheduled");

        db.collection("appointments").add(appointment)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        DocumentReference docRef = task.getResult();
                        // Update with appointmentId
                        docRef.update("appointmentId", docRef.getId())
                                .addOnCompleteListener(updateTask -> {
                                    if (listener != null) {
                                        listener.onComplete(task);
                                    }
                                });
                    } else {
                        if (listener != null) {
                            listener.onComplete(task);
                        }
                    }
                });
    }

    public void getUserAppointments(String userId, OnCompleteListener<QuerySnapshot> listener) {
        // No orderBy to avoid composite index requirement - we'll sort in memory
        db.collection("appointments")
                .whereEqualTo("userId", userId)
                .get()
                .addOnCompleteListener(listener);
    }

    public void getUpcomingAppointments(String userId, OnCompleteListener<QuerySnapshot> listener) {
        // No orderBy to avoid composite index requirement - we'll filter and sort in memory
        db.collection("appointments")
                .whereEqualTo("userId", userId)
                .get()
                .addOnCompleteListener(listener);
    }

    // Health Record operations
    public void createHealthRecord(String userId, HealthRecord record, OnCompleteListener<DocumentReference> listener) {
        CollectionReference healthRecordsRef = db.collection("users").document(userId)
                .collection("healthRecords");
        
        healthRecordsRef.add(record)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        DocumentReference docRef = task.getResult();
                        docRef.update("recordId", docRef.getId())
                                .addOnCompleteListener(updateTask -> {
                                    if (listener != null) {
                                        listener.onComplete(task);
                                    }
                                });
                    } else {
                        if (listener != null) {
                            listener.onComplete(task);
                        }
                    }
                });
    }

    public void getHealthRecords(String userId, String type, OnCompleteListener<QuerySnapshot> listener) {
        db.collection("users").document(userId)
                .collection("healthRecords")
                .whereEqualTo("type", type)
                .get()
                .addOnCompleteListener(listener);
    }

    public void getHealthRecordsByDateRange(String userId, String type, String startDate, String endDate, OnCompleteListener<QuerySnapshot> listener) {
        db.collection("users").document(userId)
                .collection("healthRecords")
                .whereEqualTo("type", type)
                .whereGreaterThanOrEqualTo("date", startDate)
                .whereLessThanOrEqualTo("date", endDate)
                .get()
                .addOnCompleteListener(listener);
    }

    public void getHealthRecordsByDate(String userId, String type, String date, OnCompleteListener<QuerySnapshot> listener) {
        db.collection("users").document(userId)
                .collection("healthRecords")
                .whereEqualTo("type", type)
                .whereEqualTo("date", date)
                .get()
                .addOnCompleteListener(listener);
    }

    public void updateHealthRecord(String userId, String recordId, HealthRecord record, OnCompleteListener<Void> listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("systolic", record.getSystolic());
        updates.put("diastolic", record.getDiastolic());
        updates.put("pulse", record.getPulse());
        updates.put("date", record.getDate());
        updates.put("time", record.getTime());
        updates.put("timestamp", record.getTimestamp());
        
        db.collection("users").document(userId)
                .collection("healthRecords")
                .document(recordId)
                .update(updates)
                .addOnCompleteListener(listener);
    }

    public void deleteHealthRecord(String userId, String recordId, OnCompleteListener<Void> listener) {
        db.collection("users").document(userId)
                .collection("healthRecords")
                .document(recordId)
                .delete()
                .addOnCompleteListener(listener);
    }

    public void generateSampleHealthRecords(String userId) {
        // Check if records already exist
        db.collection("users").document(userId)
                .collection("healthRecords")
                .limit(1)
                .get()
                .addOnCompleteListener(checkTask -> {
                    if (checkTask.isSuccessful() && !checkTask.getResult().isEmpty()) {
                        // Records already exist, skip generation
                        return;
                    }

                    // Generate data for past 2 months (60 days)
                    java.util.Calendar baseCalendar = java.util.Calendar.getInstance();
                    java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
                    java.text.SimpleDateFormat timeFormat = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
                    java.util.Random random = new java.util.Random();

                    for (int day = 0; day < 60; day++) {
                        java.util.Calendar dayCalendar = (java.util.Calendar) baseCalendar.clone();
                        dayCalendar.add(java.util.Calendar.DAY_OF_YEAR, -day);
                        String dateStr = dateFormat.format(dayCalendar.getTime());

                        // Random entries per day (0-3)
                        int entriesPerDay = random.nextInt(4);

                        for (int entry = 0; entry < entriesPerDay; entry++) {
                            // Random time throughout the day
                            int hour = random.nextInt(24);
                            int minute = random.nextInt(60);
                            String timeStr = String.format("%02d:%02d", hour, minute);

                            // Random values
                            int systolic = 100 + random.nextInt(41); // 100-140
                            int diastolic = 60 + random.nextInt(31); // 60-90
                            int pulse = 60 + random.nextInt(41); // 60-100

                            HealthRecord record = new HealthRecord();
                            record.setType("blood_pressure");
                            record.setSystolic(systolic);
                            record.setDiastolic(diastolic);
                            record.setPulse(pulse);
                            record.setDate(dateStr);
                            record.setTime(timeStr);
                            record.setTimestamp(Timestamp.now());
                            record.setSource("manual");

                            db.collection("users").document(userId)
                                    .collection("healthRecords")
                                    .add(record)
                                    .addOnSuccessListener(docRef -> {
                                        docRef.update("recordId", docRef.getId());
                                    });
                        }
                    }
                });
    }

    public void createReview(String appointmentId, String doctorId, String patientId, String patientName,
                            double rating, String comment, OnCompleteListener<DocumentReference> listener) {
        Review review = new Review();
        review.setAppointmentId(appointmentId);
        review.setDoctorId(doctorId);
        review.setPatientId(patientId);
        review.setPatientName(patientName);
        review.setRating(rating);
        review.setComment(comment);
        review.setTimestamp(Timestamp.now());

        db.collection("reviews").add(review)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        String reviewId = task.getResult().getId();
                        task.getResult().update("reviewId", reviewId);
                    }
                    if (listener != null) {
                        listener.onComplete(task);
                    }
                });
    }

    public void updateDoctorRating(String doctorId, OnCompleteListener<Void> listener) {
        // Get all reviews for this doctor
        db.collection("reviews")
                .whereEqualTo("doctorId", doctorId)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        double totalRating = 0.0;
                        int reviewCount = 0;

                        for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                            Review review = doc.toObject(Review.class);
                            if (review != null) {
                                totalRating += review.getRating();
                                reviewCount++;
                            }
                        }

                        // Calculate average rating
                        double averageRating = reviewCount > 0 ? totalRating / reviewCount : 0.0;

                        // Update doctor document
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("rating", averageRating);
                        updates.put("reviewCount", reviewCount);

                        db.collection("doctors").document(doctorId).update(updates)
                                .addOnCompleteListener(updateTask -> {
                                    if (listener != null) {
                                        listener.onComplete(updateTask);
                                    }
                                });
                    } else {
                        if (listener != null) {
                            // Create a failed Task<Void> from the error
                            Exception exception = task.getException();
                            if (exception == null) {
                                exception = new Exception("Failed to fetch reviews");
                            }
                            Task<Void> failedTask = Tasks.forException(exception);
                            listener.onComplete(failedTask);
                        }
                    }
                });
    }
}

