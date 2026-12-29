package com.uitm.findit.model;

/** Node "notifications" dalam Firebase. Skrip push-relay baca node ni dan hantar push melalui FCM. */
public class AppNotification {
    public String notificationId;
    public String toUserId;
    public String fromId;
    public String title;
    public String body;
    public String itemId;
    public boolean sent;
    public long createdAt;

    public AppNotification() { }
}
