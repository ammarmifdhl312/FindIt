package com.uitm.findit.util;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.uitm.findit.model.User;

/** Satu tempat untuk semua rujukan ke Firebase. */
public final class Db {
    private Db() { }

    public interface UserCallback {
        /** user = null kalau profile gagal dibaca. */
        void onResult(User user);
    }

    public static DatabaseReference root() { return FirebaseDatabase.getInstance().getReference(); }
    public static DatabaseReference users() { return root().child("users"); }
    public static DatabaseReference items() { return root().child("items"); }
    public static DatabaseReference claims() { return root().child("claims"); }
    public static DatabaseReference qrTags() { return root().child("qrTags"); }
    public static DatabaseReference notifications() { return root().child("notifications"); }

    /** ID user yang sedang login, atau null. */
    public static String uid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? null : user.getUid();
    }

    /** Ambil profile user yang sedang login. */
    public static void loadMe(UserCallback callback) {
        String uid = uid();
        if (uid == null) {
            callback.onResult(null);
            return;
        }
        users().child(uid).get().addOnCompleteListener(task -> {
            User me = task.isSuccessful() ? task.getResult().getValue(User.class) : null;
            boolean complete = me != null && me.name != null && me.phoneNumber != null;
            callback.onResult(complete ? me : null);
        });
    }
}
