package com.example.campussuperapp.notifications;

import com.google.firebase.firestore.DocumentId;

public class NotificationItem {
    @DocumentId
    private String id;
    private String title;
    private String message;
    private String type; // "Announcement", "Event", "Complaint", "General"
    private long timestamp;

    public NotificationItem() {
        // Required for Firestore
    }

    public NotificationItem(String title, String message, String type, long timestamp) {
        this.title = title;
        this.message = message;
        this.type = type;
        this.timestamp = timestamp;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
