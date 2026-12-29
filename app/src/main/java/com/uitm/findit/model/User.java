package com.uitm.findit.model;

/** Node "users" dalam Firebase. */
public class User {
    public String userId;
    public String name;
    public String email;
    public String phoneNumber;
    public String fcmToken;
    public long createdAt;

    public User() { } // Firebase perlukan constructor kosong
}
