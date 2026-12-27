package com.example.campussuperapp.notifications;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class NotificationRepository {

    public interface ListListener {
        void onData(@NonNull List<NotificationItem> list);
        void onError(@NonNull String message);
    }

    public static ListenerRegistration listen(@NonNull ListListener listener) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        List<NotificationItem> announcementsList = new ArrayList<>();
        List<NotificationItem> eventsList = new ArrayList<>();
        List<NotificationItem> complaintsList = new ArrayList<>();

        Runnable updateCombined = () -> {
            List<NotificationItem> combined = new ArrayList<>();
            combined.addAll(announcementsList);
            combined.addAll(eventsList);
            combined.addAll(complaintsList);

            // Sort descending by timestamp (newest first)
            combined.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

            if (combined.isEmpty()) {
                combined.add(new NotificationItem(
                        "Welcome to Campus SuperApp!",
                        "Stay updated with latest announcements, events, and complaints.",
                        "General",
                        System.currentTimeMillis()
                ));
            }

            listener.onData(combined);
        };

        ListenerRegistration regAnnouncements = db.collection("announcements")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) return;
                    announcementsList.clear();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            String title = doc.getString("title");
                            String desc = doc.getString("description");
                            Date createdAt = doc.getDate("createdAt");
                            long time = createdAt != null ? createdAt.getTime() : System.currentTimeMillis();
                            if (title != null) {
                                announcementsList.add(new NotificationItem(
                                        "Announcement: " + title,
                                        desc != null ? desc : "",
                                        "Announcement",
                                        time
                                ));
                            }
                        }
                    }
                    updateCombined.run();
                });

        ListenerRegistration regEvents = db.collection("events")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) return;
                    eventsList.clear();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            String title = doc.getString("title");
                            String venue = doc.getString("venue");
                            Date eventTime = doc.getDate("eventTime");
                            Date createdAt = doc.getDate("createdAt");
                            long time = createdAt != null ? createdAt.getTime() : (eventTime != null ? eventTime.getTime() : System.currentTimeMillis());
                            if (title != null) {
                                eventsList.add(new NotificationItem(
                                        "Event: " + title,
                                        (venue != null ? venue : "Campus") + (eventTime != null ? " • " + eventTime : ""),
                                        "Event",
                                        time
                                ));
                            }
                        }
                    }
                    updateCombined.run();
                });

        ListenerRegistration regComplaints = db.collection("complaints")
                .addSnapshotListener((snap, error) -> {
                    if (error != null) return;
                    complaintsList.clear();
                    if (snap != null) {
                        for (DocumentSnapshot doc : snap.getDocuments()) {
                            String title = doc.getString("title");
                            String category = doc.getString("category");
                            String status = doc.getString("status");
                            Date createdAt = doc.getDate("createdAt");
                            long time = createdAt != null ? createdAt.getTime() : System.currentTimeMillis();
                            if (title != null) {
                                complaintsList.add(new NotificationItem(
                                        "Complaint: " + title,
                                        "Status: " + (status != null ? status : "Pending") + (category != null ? " (" + category + ")" : ""),
                                        "Complaint",
                                        time
                                ));
                            }
                        }
                    }
                    updateCombined.run();
                });

        return () -> {
            regAnnouncements.remove();
            regEvents.remove();
            regComplaints.remove();
        };
    }
}
