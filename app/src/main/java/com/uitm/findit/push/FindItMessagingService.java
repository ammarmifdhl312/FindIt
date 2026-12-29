package com.uitm.findit.push;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.uitm.findit.util.Db;

import java.util.Map;

/** Terima push dari Firebase Cloud Messaging. */
public class FindItMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        saveToken(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        Map<String, String> data = message.getData();
        NotificationHelper.show(this, data.get("title"), data.get("body"), data.get("itemId"));
    }

    /** Panggil selepas login supaya token phone ni disimpan pada akaun yang betul. */
    public static void registerToken() {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(FindItMessagingService::saveToken);
    }

    private static void saveToken(String token) {
        String uid = Db.uid();
        if (uid != null) Db.users().child(uid).child("fcmToken").setValue(token);
    }
}
