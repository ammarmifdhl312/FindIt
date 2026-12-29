package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.Query;
import com.uitm.findit.R;
import com.uitm.findit.adapter.TextRowAdapter;
import com.uitm.findit.databinding.DialogTagBinding;
import com.uitm.findit.model.QrTag;
import com.uitm.findit.util.DateUtils;
import com.uitm.findit.util.Db;
import com.uitm.findit.util.QrUtils;

import java.util.ArrayList;
import java.util.List;

/** Senarai QR tag milik user. Boleh tambah, buka dan padam. */
public class MyTagsActivity extends BaseListActivity {
    private final TextRowAdapter adapter = new TextRowAdapter();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (binding == null) return;
        binding.list.setAdapter(adapter);
        binding.addButton.setVisibility(View.VISIBLE);
        binding.addButton.setOnClickListener(v -> showAddDialog());
    }

    @Override
    protected Query createQuery(String uid) {
        return Db.qrTags().orderByChild("ownerId").equalTo(uid);
    }

    @Override
    protected void showData(DataSnapshot snapshot) {
        List<TextRowAdapter.Row> rows = new ArrayList<>();
        for (DataSnapshot child : snapshot.getChildren()) {
            QrTag tag = child.getValue(QrTag.class);
            if (tag == null) continue;
            rows.add(new TextRowAdapter.Row(R.drawable.ic_qr_blue, tag.label, "Created " + DateUtils.format(tag.createdAt),
                    () -> openTag(tag), () -> confirmDelete(tag)));
        }
        adapter.submit(rows);
    }

    private void openTag(QrTag tag) {
        startActivity(new Intent(this, QrDisplayActivity.class)
                .putExtra(QrDisplayActivity.EXTRA_CONTENT, QrUtils.tagContent(tag.tagId))
                .putExtra(QrDisplayActivity.EXTRA_TITLE, tag.label)
                .putExtra(QrDisplayActivity.EXTRA_NOTE, "Print this and attach it to your item")
                .putExtra(QrDisplayActivity.EXTRA_CAN_SHARE, true));
    }

    private void showAddDialog() {
        DialogTagBinding form = DialogTagBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("New QR tag")
                .setMessage("Anyone who scans this tag can see your name. Your phone number is used to contact you when the item is found.")
                .setView(form.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Create", null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String label = form.labelInput.getText().toString().trim();
            if (label.isEmpty()) {
                form.labelLayout.setError("Enter a label, e.g. Black wallet");
                return;
            }
            dialog.dismiss();
            createTag(label);
        });
    }

    private void createTag(String label) {
        Db.loadMe(me -> {
            if (me == null) {
                toast("Could not load your profile. Check your internet.");
                return;
            }
            DatabaseReference ref = Db.qrTags().push();
            QrTag tag = new QrTag();
            tag.tagId = ref.getKey();
            tag.ownerId = Db.uid();
            tag.ownerName = me.name;
            tag.ownerPhone = me.phoneNumber;
            tag.label = label;
            tag.createdAt = System.currentTimeMillis();
            ref.setValue(tag)
                    .addOnSuccessListener(unused -> openTag(tag))
                    .addOnFailureListener(e -> toast("Could not create the tag: " + e.getMessage()));
        });
    }

    private void confirmDelete(QrTag tag) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete \"" + tag.label + "\"?")
                .setMessage("The printed tag will stop working.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> Db.qrTags().child(tag.tagId).removeValue()
                        .addOnFailureListener(e -> toast("Could not delete the tag")))
                .show();
    }
}
