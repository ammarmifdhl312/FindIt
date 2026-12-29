package com.uitm.findit.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.zxing.WriterException;
import com.uitm.findit.databinding.ActivityQrDisplayBinding;
import com.uitm.findit.util.QrUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Papar QR: tag untuk dicetak, atau QR handover untuk di-scan oleh finder. */
public class QrDisplayActivity extends AppCompatActivity {
    public static final String EXTRA_CONTENT = "content";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_NOTE = "note";
    public static final String EXTRA_CAN_SHARE = "canShare";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityQrDisplayBinding binding = ActivityQrDisplayBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.titleText.setText(getIntent().getStringExtra(EXTRA_TITLE));
        binding.noteText.setText(getIntent().getStringExtra(EXTRA_NOTE));
        try {
            Bitmap qr = QrUtils.create(getIntent().getStringExtra(EXTRA_CONTENT));
            binding.qrImage.setImageBitmap(qr);
            if (getIntent().getBooleanExtra(EXTRA_CAN_SHARE, false)) {
                binding.shareButton.setVisibility(View.VISIBLE);
                binding.shareButton.setOnClickListener(v -> share(qr));
            }
        } catch (WriterException e) {
            Toast.makeText(this, "Could not create the QR code", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void share(Bitmap qr) {
        File folder = new File(getCacheDir(), "images");
        File file = new File(folder, "findit_tag.png");
        try {
            if (!folder.exists() && !folder.mkdirs()) throw new IOException("No cache folder");
            try (FileOutputStream out = new FileOutputStream(file)) {
                qr.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
        } catch (IOException e) {
            Toast.makeText(this, "Could not save the QR image", Toast.LENGTH_LONG).show();
            return;
        }
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
        Intent intent = new Intent(Intent.ACTION_SEND)
                .setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, "Share or print QR tag"));
    }
}
