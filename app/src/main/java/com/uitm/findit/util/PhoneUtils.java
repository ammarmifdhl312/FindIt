package com.uitm.findit.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

/** Nombor telefon Malaysia dan pautan WhatsApp. */
public final class PhoneUtils {
    private PhoneUtils() { }

    /** 012-345 6789 atau +60123456789 jadi 60123456789. Pulangkan null kalau tak sah. */
    public static String normalise(String input) {
        String digits = input.replaceAll("[^0-9]", "");
        if (digits.startsWith("0")) digits = "6" + digits;
        return digits.matches("601[0-9]{8,9}") ? digits : null;
    }

    public static void openWhatsApp(Context context, String phone, String message) {
        Uri uri = Uri.parse("https://wa.me/" + phone + "?text=" + Uri.encode(message));
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, "WhatsApp or a browser is needed", Toast.LENGTH_SHORT).show();
        }
    }
}
