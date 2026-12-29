package com.uitm.findit.ui;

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

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.uitm.findit.databinding.FragmentMapBinding;
import com.uitm.findit.model.Item;
import com.uitm.findit.util.Db;
import com.uitm.findit.util.LocationHelper;
import com.uitm.findit.util.MapUtils;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;

/** Peta: pin merah = lost, pin hijau = found. Tekan pin untuk buka item. */
public class MapFragment extends Fragment {
    private FragmentMapBinding binding;
    private Query query;
    private final List<Marker> pins = new ArrayList<>();

    private final ActivityResultLauncher<String[]> permission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> goToMyLocation());

    private final ValueEventListener listener = new ValueEventListener() {
        @Override
        public void onDataChange(@NonNull DataSnapshot snapshot) {
            drawPins(snapshot);
        }

        @Override
        public void onCancelled(@NonNull DatabaseError error) {
            Toast.makeText(requireContext(), "Could not load items: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    };

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        MapUtils.setup(binding.map, MapUtils.DEFAULT_LOCATION, 16);
        binding.locationButton.setOnClickListener(v -> askLocation());
        askLocation();
    }

    @Override
    public void onStart() {
        super.onStart();
        query = Db.items().orderByChild("createdAt").limitToLast(200);
        query.addValueEventListener(listener);
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.map.onResume();
    }

    @Override
    public void onPause() {
        binding.map.onPause();
        super.onPause();
    }

    @Override
    public void onStop() {
        query.removeEventListener(listener);
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        pins.clear();
        binding = null;
    }

    private void drawPins(DataSnapshot snapshot) {
        if (binding == null) return;
        binding.map.getOverlays().removeAll(pins);
        pins.clear();
        for (DataSnapshot child : snapshot.getChildren()) {
            Item item = child.getValue(Item.class);
            if (item == null || Item.RETURNED.equals(item.status)) continue;
            Marker pin = MapUtils.createPin(binding.map,
                    new GeoPoint(item.latitude, item.longitude), Item.LOST.equals(item.type));
            pin.setOnMarkerClickListener((marker, map) -> {
                Intent intent = new Intent(requireContext(), ItemDetailActivity.class);
                intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.itemId);
                startActivity(intent);
                return true;
            });
            pins.add(pin);
        }
        binding.map.getOverlays().addAll(pins);
        binding.map.invalidate();
    }

    private void askLocation() {
        if (LocationHelper.hasPermission(requireContext())) goToMyLocation();
        else permission.launch(LocationHelper.PERMISSIONS);
    }

    private void goToMyLocation() {
        if (binding == null || !LocationHelper.hasPermission(requireContext())) return;
        LocationHelper.getCurrent(requireContext(), location -> {
            if (binding == null || location == null) return;
            binding.map.getController().animateTo(new GeoPoint(location.getLatitude(), location.getLongitude()));
        });
    }
}
