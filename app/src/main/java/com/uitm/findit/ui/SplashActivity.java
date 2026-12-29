package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.uitm.findit.databinding.ActivitySplashBinding;
import com.uitm.findit.util.Db;

/** Skrin pertama. Kalau dah login terus ke Home, kalau belum ke Login. */
public class SplashActivity extends AppCompatActivity {
    private static final long DELAY_MS = 1500;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(ActivitySplashBinding.inflate(getLayoutInflater()).getRoot());
        handler.postDelayed(() -> {
            Class<?> next = Db.uid() != null ? MainActivity.class : LoginActivity.class;
            startActivity(new Intent(this, next));
            finish();
        }, DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
