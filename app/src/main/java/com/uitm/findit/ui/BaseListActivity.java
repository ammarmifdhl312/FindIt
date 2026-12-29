package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.uitm.findit.databinding.ActivityListBinding;
import com.uitm.findit.util.Db;

/** Kod sama untuk semua skrin senarai: baca satu query Firebase secara live dan paparkan. */
public abstract class BaseListActivity extends AppCompatActivity {
    protected ActivityListBinding binding;
    private Query query;

    private final ValueEventListener listener = new ValueEventListener() {
        @Override
        public void onDataChange(@NonNull DataSnapshot snapshot) {
            binding.progress.setVisibility(View.GONE);
            binding.emptyText.setVisibility(snapshot.hasChildren() ? View.GONE : View.VISIBLE);
            showData(snapshot);
        }

        @Override
        public void onCancelled(@NonNull DatabaseError error) {
            binding.progress.setVisibility(View.GONE);
            toast("Could not load: " + error.getMessage());
        }
    };

    protected abstract Query createQuery(String uid);

    protected abstract void showData(DataSnapshot snapshot);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Db.uid() == null) {
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }
        binding = ActivityListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.list.setLayoutManager(new LinearLayoutManager(this));
        query = createQuery(Db.uid());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (query != null) query.addValueEventListener(listener);
    }

    @Override
    protected void onStop() {
        if (query != null) query.removeEventListener(listener);
        super.onStop();
    }

    protected void openItem(String itemId) {
        startActivity(new Intent(this, ItemDetailActivity.class).putExtra(ItemDetailActivity.EXTRA_ITEM_ID, itemId));
    }

    protected void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
