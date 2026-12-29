package com.uitm.findit.util;

import android.content.Context;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;

import com.uitm.findit.R;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.File;

/** Tetapan peta OpenStreetMap (library osmdroid). Percuma dan tak perlu API key. */
public final class MapUtils {
    /** UiTM Shah Alam, dipakai kalau lokasi user tak ada. */
    public static final GeoPoint DEFAULT_LOCATION = new GeoPoint(3.0698, 101.5037);

    private MapUtils() { }

    /** Panggil sekali dalam Application, sebelum mana-mana peta dibuka. */
    public static void init(Context context) {
        File folder = new File(context.getCacheDir(), "osmdroid");
        Configuration.getInstance().setUserAgentValue(context.getPackageName()); // syarat server OpenStreetMap
        Configuration.getInstance().setOsmdroidBasePath(folder);
        Configuration.getInstance().setOsmdroidTileCache(new File(folder, "tiles"));
    }

    public static void setup(MapView map, GeoPoint centre, double zoom) {
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setTilesScaledToDpi(true);
        map.setMultiTouchControls(true);
        map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        map.getOverlays().add(new CopyrightOverlay(map.getContext())); // kredit wajib OpenStreetMap
        map.getController().setZoom(zoom);
        map.getController().setCenter(centre);
    }

    /** Pin merah untuk lost, pin hijau untuk found. */
    public static Marker createPin(MapView map, GeoPoint position, boolean lost) {
        Marker marker = new Marker(map);
        marker.setPosition(position);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setInfoWindow(null);
        Drawable icon = ContextCompat.getDrawable(map.getContext(), R.drawable.ic_pin);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(map.getContext().getColor(lost ? R.color.lost : R.color.found));
            marker.setIcon(icon);
        }
        return marker;
    }
}
