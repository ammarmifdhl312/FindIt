package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.uitm.findit.R;
import com.uitm.findit.adapter.ItemAdapter;
import com.uitm.findit.databinding.FragmentHomeBinding;
import com.uitm.findit.model.Item;
import com.uitm.findit.util.DateUtils;
import com.uitm.findit.util.Db;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Senarai item dengan search dan filter (jenis, kategori, tarikh). */
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private ItemAdapter adapter;
    private Query query;
    private final List<Item> allItems = new ArrayList<>();

    private final ValueEventListener listener = new ValueEventListener() {
        @Override
        public void onDataChange(@NonNull DataSnapshot snapshot) {
            allItems.clear();
            for (DataSnapshot child : snapshot.getChildren()) {
                Item item = child.getValue(Item.class);
                if (item != null && !Item.RETURNED.equals(item.status)) allItems.add(0, item); // terbaru di atas
            }
            binding.progress.setVisibility(View.GONE);
            applyFilter();
        }

        @Override
        public void onCancelled(@NonNull DatabaseError error) {
            binding.progress.setVisibility(View.GONE);
            Toast.makeText(requireContext(), "Could not load items: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    };

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        adapter = new ItemAdapter(item -> {
            Intent intent = new Intent(requireContext(), ItemDetailActivity.class);
            intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.itemId);
            startActivity(intent);
        });
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);

        Db.loadMe(me -> {
            if (binding != null && me != null) binding.greetingText.setText("Hello, " + me.name.split(" ")[0] + "!");
        });

        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { applyFilter(); }
        });
        binding.typeGroup.setOnCheckedStateChangeListener((group, ids) -> applyFilter());

        AdapterView.OnItemSelectedListener onSelected = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View v, int position, long id) { applyFilter(); }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        };
        binding.categorySpinner.setOnItemSelectedListener(onSelected);
        binding.dateSpinner.setOnItemSelectedListener(onSelected);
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
        super.onDestroyView();
        binding = null;
    }

    private void applyFilter() {
        if (binding == null) return;
        String text = binding.searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        int typeId = binding.typeGroup.getCheckedChipId();
        String category = binding.categorySpinner.getSelectedItemPosition() <= 0
                ? null : binding.categorySpinner.getSelectedItem().toString();
        long earliest = earliestDate(binding.dateSpinner.getSelectedItemPosition());

        List<Item> result = new ArrayList<>();
        for (Item item : allItems) {
            if (typeId == R.id.chip_lost && !Item.LOST.equals(item.type)) continue;
            if (typeId == R.id.chip_found && !Item.FOUND.equals(item.type)) continue;
            if (category != null && !category.equals(item.category)) continue;
            if (item.dateReported < earliest) continue;
            String searchable = (item.title + " " + item.description).toLowerCase(Locale.ROOT);
            if (!searchable.contains(text)) continue;
            result.add(item);
        }
        adapter.submit(result);
        boolean loading = binding.progress.getVisibility() == View.VISIBLE;
        binding.emptyText.setVisibility(result.isEmpty() && !loading ? View.VISIBLE : View.GONE);
    }

    /** Susunan ikut @array/date_filters: Any date, Today, Last 7 days, Last 30 days. */
    private static long earliestDate(int position) {
        switch (position) {
            case 1: return DateUtils.startOfToday();
            case 2: return DateUtils.startOfToday() - 6 * DateUtils.DAY;
            case 3: return DateUtils.startOfToday() - 29 * DateUtils.DAY;
            default: return 0;
        }
    }
}
