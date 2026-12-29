package com.uitm.findit.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

/** Ambil lokasi GPS semasa. */
public final class LocationHelper {
    public static final String[] PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};

    private LocationHelper() { }

    public interface Callback {
        /** location = null kalau GPS off atau lokasi tak dapat dibaca. */
        void onLocation(Location location);
    }

    public static boolean hasPermission(Context context) {
        for (String permission : PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) return true;
        }
        return false;
    }

    @SuppressLint("MissingPermission") // pemanggil mesti semak hasPermission() dulu
    public static void getCurrent(Context context, Callback callback) {
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(context);
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                callback.onLocation(task.getResult());
            } else {
                client.getLastLocation().addOnCompleteListener(last ->
                        callback.onLocation(last.isSuccessful() ? last.getResult() : null));
            }
        });
    }
}
