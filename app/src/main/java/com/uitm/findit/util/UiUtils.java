package com.uitm.findit.util;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.TextView;

import com.uitm.findit.R;
import com.uitm.findit.model.Claim;
import com.uitm.findit.model.Item;

import java.util.Locale;

/** Label warna kecil (pill) untuk jenis dan status. */
public final class UiUtils {
    private UiUtils() { }

    public static void showType(TextView view, String type) {
        boolean lost = Item.LOST.equals(type);
        paint(view, lost ? "LOST" : "FOUND", lost ? R.color.lost : R.color.found,
                lost ? R.color.lost_bg : R.color.found_bg);
    }

    /** Item yang masih open tak perlukan label status. */
    public static void showItemStatus(TextView view, String status) {
        view.setVisibility(status == null || Item.OPEN.equals(status) ? View.GONE : View.VISIBLE);
        if (Item.RETURNED.equals(status)) paint(view, "RETURNED", R.color.primary, R.color.primary_container);
        else paint(view, "CLAIMED", R.color.claimed, R.color.claimed_bg);
    }

    public static void showClaimStatus(TextView view, String status) {
        String text = status.toUpperCase(Locale.ROOT);
        if (Claim.APPROVED.equals(status)) paint(view, text, R.color.found, R.color.found_bg);
        else if (Claim.REJECTED.equals(status)) paint(view, text, R.color.lost, R.color.lost_bg);
        else paint(view, text, R.color.claimed, R.color.claimed_bg);
    }

    private static void paint(TextView view, String text, int textColour, int backgroundColour) {
        view.setText(text);
        view.setTextColor(view.getContext().getColor(textColour));
        view.setBackgroundTintList(ColorStateList.valueOf(view.getContext().getColor(backgroundColour)));
    }
}
