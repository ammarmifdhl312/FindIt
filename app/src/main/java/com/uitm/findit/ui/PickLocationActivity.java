package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.uitm.findit.R;
import com.uitm.findit.databinding.ActivityPickLocationBinding;

/** Gerakkan peta sampai pin di tengah berada di tempat yang betul. */
public class PickLocationActivity extends AppCompatActivity {
    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";
    private GoogleMap map;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityPickLocationBinding binding = ActivityPickLocationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        LatLng start = getIntent().hasExtra(EXTRA_LAT)
                ? new LatLng(getIntent().getDoubleExtra(EXTRA_LAT, 0), getIntent().getDoubleExtra(EXTRA_LNG, 0))
                : MapFragment.DEFAULT_LOCATION;
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(googleMap -> {
                map = googleMap;
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(start, 17f));
                binding.confirmButton.setEnabled(true);
            });
        }
        binding.confirmButton.setOnClickListener(v -> {
            LatLng target = map.getCameraPosition().target;
            setResult(RESULT_OK, new Intent()
                    .putExtra(EXTRA_LAT, target.latitude)
                    .putExtra(EXTRA_LNG, target.longitude));
            finish();
        });
    }
}
