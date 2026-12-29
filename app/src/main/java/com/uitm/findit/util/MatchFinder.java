package com.uitm.findit.util;

import android.location.Location;

import com.google.firebase.database.DataSnapshot;
import com.uitm.findit.model.Item;

/** Padanan ikut peraturan: kategori sama, lokasi dekat dan tarikh dekat. */
public final class MatchFinder {
    private static final float MAX_DISTANCE_METRES = 1000f;
    private static final long MAX_DATE_GAP = 14 * DateUtils.DAY;

    private MatchFinder() { }

    /** Cari post jenis bertentangan yang sepadan, kemudian hantar alert kepada orang yang hilang barang. */
    public static void notifyMatches(Item newItem) {
        Db.items().orderByChild("category").equalTo(newItem.category).get().addOnSuccessListener(snapshot -> {
            for (DataSnapshot child : snapshot.getChildren()) {
                Item other = child.getValue(Item.class);
                if (other == null || !isMatch(newItem, other)) continue;
                Item lost = Item.LOST.equals(newItem.type) ? newItem : other;
                Item found = Item.FOUND.equals(newItem.type) ? newItem : other;
                Notifier.send(lost.postedBy, "Possible match",
                        "\"" + found.title + "\" may be your lost item \"" + lost.title + "\"", found.itemId);
            }
        });
    }

    static boolean isMatch(Item a, Item b) {
        if (a.type == null || a.type.equals(b.type)) return false;
        if (a.postedBy.equals(b.postedBy)) return false;
        if (!Item.OPEN.equals(a.status) || !Item.OPEN.equals(b.status)) return false;
        if (Math.abs(a.dateReported - b.dateReported) > MAX_DATE_GAP) return false;
        float[] distance = new float[1];
        Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, distance);
        return distance[0] <= MAX_DISTANCE_METRES;
    }
}
