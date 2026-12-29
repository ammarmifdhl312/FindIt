package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.uitm.findit.databinding.ActivityPickLocationBinding;
import com.uitm.findit.util.MapUtils;

import org.osmdroid.api.IGeoPoint;
import org.osmdroid.util.GeoPoint;

/** Gerakkan peta sampai pin di tengah berada di tempat yang betul. */
public class PickLocationActivity extends AppCompatActivity {
    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";
    private ActivityPickLocationBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPickLocationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GeoPoint start = getIntent().hasExtra(EXTRA_LAT)
                ? new GeoPoint(getIntent().getDoubleExtra(EXTRA_LAT, 0), getIntent().getDoubleExtra(EXTRA_LNG, 0))
                : MapUtils.DEFAULT_LOCATION;
        MapUtils.setup(binding.map, start, 18);

        binding.confirmButton.setOnClickListener(v -> {
            IGeoPoint centre = binding.map.getMapCenter();
            setResult(RESULT_OK, new Intent()
                    .putExtra(EXTRA_LAT, centre.getLatitude())
                    .putExtra(EXTRA_LNG, centre.getLongitude()));
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding.map.onResume();
    }

    @Override
    protected void onPause() {
        binding.map.onPause();
        super.onPause();
    }
}
