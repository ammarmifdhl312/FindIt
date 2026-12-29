package com.uitm.findit.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Hash jawapan rahsia supaya jawapan asal tak disimpan dalam database. */
public final class HashUtils {
    private HashUtils() { }

    /** itemId dijadikan salt, jadi jawapan sama pada dua item hasilkan hash berbeza. */
    public static String hashAnswer(String itemId, String answer) {
        String clean = answer.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((itemId + ":" + clean).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) hex.append(String.format(Locale.ROOT, "%02x", b));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
