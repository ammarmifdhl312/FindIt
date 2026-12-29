package com.uitm.findit.util;

import com.google.firebase.database.DatabaseReference;
import com.uitm.findit.model.AppNotification;

/** Simpan notifikasi dalam Firebase. Skrip push-relay akan hantar sebagai push (FCM). */
public final class Notifier {
    private Notifier() { }

    public static void send(String toUserId, String title, String body, String itemId) {
        String me = Db.uid();
        if (me == null || toUserId == null) return;
        DatabaseReference ref = Db.notifications().push();
        AppNotification n = new AppNotification();
        n.notificationId = ref.getKey();
        n.toUserId = toUserId;
        n.fromId = me;
        n.title = title;
        n.body = body;
        n.itemId = itemId;
        n.sent = false;
        n.createdAt = System.currentTimeMillis();
        ref.setValue(n);
    }
}
