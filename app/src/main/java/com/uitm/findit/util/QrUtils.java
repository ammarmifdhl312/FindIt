package com.uitm.findit.util;

import android.graphics.Bitmap;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.journeyapps.barcodescanner.BarcodeEncoder;

/** Format isi QR Find-It dan penjana gambar QR. */
public final class QrUtils {
    public static final String TAG_PREFIX = "FINDIT:TAG:";
    public static final String HANDOVER_PREFIX = "FINDIT:HANDOVER:";

    private QrUtils() { }

    public static String tagContent(String tagId) {
        return TAG_PREFIX + tagId;
    }

    public static String handoverContent(String claimId, String code) {
        return HANDOVER_PREFIX + claimId + ":" + code;
    }

    public static Bitmap create(String content) throws WriterException {
        return new BarcodeEncoder().encodeBitmap(content, BarcodeFormat.QR_CODE, 800, 800);
    }
}
