package com.uitm.findit.ui;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.uitm.findit.R;
import com.uitm.findit.databinding.FragmentMapBinding;
import com.uitm.findit.model.Item;
import com.uitm.findit.util.Db;
import com.uitm.findit.util.LocationHelper;

/** Peta: pin merah = lost, pin hijau = found. Tekan pin untuk buka item. */
public class MapFragment extends Fragment {
    /** UiTM Shah Alam, dipakai kalau lokasi user tak ada. */
    static final LatLng DEFAULT_LOCATION = new LatLng(3.0698, 101.5037);

    private GoogleMap map;
    private Query query;
    private DataSnapshot latest;

    private final ActivityResultLauncher<String[]> permission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> showMyLocation());

    private final ValueEventListener listener = new ValueEventListener() {
        @Override
        public void onDataChange(@NonNull DataSnapshot snapshot) {
            latest = snapshot;
            drawPins();
        }

        @Override
        public void onCancelled(@NonNull DatabaseError error) {
            Toast.makeText(requireContext(), "Could not load items: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    };

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return FragmentMapBinding.inflate(inflater, container, false).getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment == null) return;
        mapFragment.getMapAsync(googleMap -> {
            if (!isAdded()) return;
            map = googleMap;
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(DEFAULT_LOCATION, 14f));
            map.setOnMarkerClickListener(marker -> {
                Intent intent = new Intent(requireContext(), ItemDetailActivity.class);
                intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, (String) marker.getTag());
                startActivity(intent);
                return true;
            });
            drawPins();
            if (LocationHelper.hasPermission(requireContext())) showMyLocation();
            else permission.launch(LocationHelper.PERMISSIONS);
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        query = Db.items().orderByChild("createdAt").limitToLast(200);
        query.addValueEventListener(listener);
    }

    @Override
    public void onStop() {
        query.removeEventListener(listener);
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        map = null;
        super.onDestroyView();
    }

    private void drawPins() {
        if (map == null || latest == null) return;
        map.clear();
        for (DataSnapshot child : latest.getChildren()) {
            Item item = child.getValue(Item.class);
            if (item == null || Item.RETURNED.equals(item.status)) continue;
            float colour = Item.LOST.equals(item.type)
                    ? BitmapDescriptorFactory.HUE_RED : BitmapDescriptorFactory.HUE_GREEN;
            Marker marker = map.addMarker(new MarkerOptions()
                    .position(new LatLng(item.latitude, item.longitude))
                    .title(item.title)
                    .icon(BitmapDescriptorFactory.defaultMarker(colour)));
            if (marker != null) marker.setTag(item.itemId);
        }
    }

    @SuppressLint("MissingPermission")
    private void showMyLocation() {
        if (map == null || !LocationHelper.hasPermission(requireContext())) return;
        map.setMyLocationEnabled(true);
        LocationHelper.getCurrent(requireContext(), location -> {
            if (map == null || location == null) return;
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(location.getLatitude(), location.getLongitude()), 16f));
        });
    }
}
