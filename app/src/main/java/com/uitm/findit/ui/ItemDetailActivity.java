package com.uitm.findit.ui;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.uitm.findit.R;
import com.uitm.findit.databinding.ActivityItemDetailBinding;
import com.uitm.findit.databinding.DialogClaimBinding;
import com.uitm.findit.databinding.RowClaimBinding;
import com.uitm.findit.model.Claim;
import com.uitm.findit.model.Item;
import com.uitm.findit.util.DateUtils;
import com.uitm.findit.util.Db;
import com.uitm.findit.util.HashUtils;
import com.uitm.findit.util.ImageUtils;
import com.uitm.findit.util.MapUtils;
import com.uitm.findit.util.Notifier;
import com.uitm.findit.util.PhoneUtils;
import com.uitm.findit.util.QrUtils;
import com.uitm.findit.util.UiUtils;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Butiran item, claim (owner), approve atau reject (finder), WhatsApp dan QR handover. */
public class ItemDetailActivity extends AppCompatActivity {
    public static final String EXTRA_ITEM_ID = "itemId";

    private ActivityItemDetailBinding binding;
    private String itemId;
    private Item item;
    private Marker pin;
    private DatabaseReference itemRef;
    private Query claimsQuery;
    private final List<Claim> claims = new ArrayList<>();

    private final ValueEventListener itemListener = new ValueEventListener() {
        @Override
        public void onDataChange(@NonNull DataSnapshot snapshot) {
            item = snapshot.getValue(Item.class);
            if (item == null) {
                toast("This post is no longer available");
                finish();
                return;
            }
            listenToClaims();
            render();
        }

        @Override
        public void onCancelled(@NonNull DatabaseError error) {
            toast("Could not load the item: " + error.getMessage());
        }
    };

    private final ValueEventListener claimsListener = new ValueEventListener() {
        @Override
        public void onDataChange(@NonNull DataSnapshot snapshot) {
            claims.clear();
            for (DataSnapshot child : snapshot.getChildren()) {
                Claim claim = child.getValue(Claim.class);
                if (claim != null && itemId.equals(claim.itemId)) claims.add(0, claim); // terbaru dulu
            }
            render();
        }

        @Override
        public void onCancelled(@NonNull DatabaseError error) {
            toast("Could not load claims: " + error.getMessage());
        }
    };

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        itemId = getIntent().getStringExtra(EXTRA_ITEM_ID);
        if (Db.uid() == null || itemId == null) {
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }
        binding = ActivityItemDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        itemRef = Db.items().child(itemId);

        MapUtils.setup(binding.map, MapUtils.DEFAULT_LOCATION, 17);
        binding.map.setOnTouchListener((v, event) -> true); // peta statik supaya skrin senang di-scroll
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding != null) binding.map.onResume();
    }

    @Override
    protected void onPause() {
        if (binding != null) binding.map.onPause();
        super.onPause();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (itemRef != null) itemRef.addValueEventListener(itemListener);
    }

    @Override
    protected void onStop() {
        if (itemRef != null) itemRef.removeEventListener(itemListener);
        if (claimsQuery != null) {
            claimsQuery.removeEventListener(claimsListener);
            claimsQuery = null;
        }
        super.onStop();
    }

    private boolean isMine() {
        return Db.uid().equals(item.postedBy);
    }

    /** Finder nampak semua claim pada item dia. Orang lain nampak claim sendiri sahaja. */
    private void listenToClaims() {
        if (claimsQuery != null) return;
        claimsQuery = Db.claims().orderByChild(isMine() ? "finderId" : "claimantId").equalTo(Db.uid());
        claimsQuery.addValueEventListener(claimsListener);
    }

    // ---------------------------------------------------------------- Paparan

    private void render() {
        if (item == null || Db.uid() == null) return;
        boolean found = Item.FOUND.equals(item.type);

        Bitmap photo = ImageUtils.base64ToBitmap(item.photoBase64, 1);
        binding.photo.setVisibility(photo == null ? View.GONE : View.VISIBLE);
        binding.photo.setImageBitmap(photo);
        binding.titleText.setText(item.title);
        UiUtils.showType(binding.typeText, item.type);
        UiUtils.showItemStatus(binding.statusText, item.status);
        binding.categoryText.setText(item.category);
        binding.dateText.setText((found ? "Found on " : "Lost on ") + DateUtils.format(item.dateReported));
        binding.posterText.setText("Posted by " + item.postedByName);
        binding.descriptionText.setText(item.description);
        renderMap();

        for (View button : new View[]{binding.claimButton, binding.foundItButton, binding.handoverButton,
                binding.whatsappButton, binding.editButton, binding.deleteButton, binding.returnedButton,
                binding.messageText, binding.claimsTitle}) {
            button.setVisibility(View.GONE);
        }
        binding.claimsList.removeAllViews();

        if (isMine()) renderForPoster(found);
        else renderForOthers(found);
    }

    private void renderMap() {
        GeoPoint position = new GeoPoint(item.latitude, item.longitude);
        binding.map.getOverlays().remove(pin);
        pin = MapUtils.createPin(binding.map, position, Item.LOST.equals(item.type));
        binding.map.getOverlays().add(pin);
        binding.map.getController().setCenter(position);
        binding.map.invalidate();
    }

    private void renderForPoster(boolean found) {
        boolean open = Item.OPEN.equals(item.status);
        if (open) show(binding.editButton, v -> startActivity(
                new Intent(this, PostItemActivity.class).putExtra(PostItemActivity.EXTRA_ITEM_ID, itemId)));
        if (!Item.CLAIMED.equals(item.status)) show(binding.deleteButton, v -> confirmDelete());
        if (open && !found) show(binding.returnedButton, v -> itemRef.child("status").setValue(Item.RETURNED)
                .addOnFailureListener(e -> toast("Could not update the item")));
        if (!found) return;

        binding.claimsTitle.setVisibility(View.VISIBLE);
        binding.claimsTitle.setText(claims.isEmpty() ? "No claims yet" : "Claims");
        for (Claim claim : claims) addClaimRow(claim);
        if (Item.CLAIMED.equals(item.status)) message("When you meet, use Scan and scan the owner's QR code.");
    }

    private void addClaimRow(Claim claim) {
        RowClaimBinding row = RowClaimBinding.inflate(getLayoutInflater(), binding.claimsList, true);
        row.nameText.setText(claim.claimantName);
        UiUtils.showClaimStatus(row.statusText, claim.status);
        row.answerText.setText("Answer: " + claim.answerGiven);
        boolean matches = item.secretAnswer != null && claim.answerGiven != null
                && item.secretAnswer.equals(HashUtils.hashAnswer(itemId, claim.answerGiven));
        row.matchText.setVisibility(item.secretAnswer == null ? View.GONE : View.VISIBLE);
        row.matchText.setText(matches ? "Matches your secret answer" : "Does not match your secret answer exactly");
        row.matchText.setTextColor(getColor(matches ? R.color.found : R.color.lost));

        boolean canDecide = Claim.PENDING.equals(claim.status) && Item.OPEN.equals(item.status);
        row.approveButton.setVisibility(canDecide ? View.VISIBLE : View.GONE);
        row.rejectButton.setVisibility(canDecide ? View.VISIBLE : View.GONE);
        row.approveButton.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Approve " + claim.claimantName + "?")
                .setMessage("Your phone number will be shared with this person. Other pending claims will be rejected.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Approve", (dialog, which) -> approve(claim))
                .show());
        row.rejectButton.setOnClickListener(v -> reject(claim));

        boolean canChat = Claim.APPROVED.equals(claim.status) && !Item.RETURNED.equals(item.status);
        row.whatsappButton.setVisibility(canChat ? View.VISIBLE : View.GONE);
        row.whatsappButton.setOnClickListener(v -> openChat(claim.claimantPhone));
    }

    private void renderForOthers(boolean found) {
        boolean open = Item.OPEN.equals(item.status);
        if (Item.RETURNED.equals(item.status)) {
            message("This item has been returned.");
            return;
        }
        if (!found) {
            if (open) show(binding.foundItButton, v -> startActivity(new Intent(this, PostItemActivity.class)
                    .putExtra(PostItemActivity.EXTRA_PREFILL_TITLE, item.title)
                    .putExtra(PostItemActivity.EXTRA_PREFILL_CATEGORY, item.category)));
            return;
        }

        Claim mine = claims.isEmpty() ? null : claims.get(0);
        if (mine != null && Claim.APPROVED.equals(mine.status)) {
            message("Your claim was approved. Contact the finder, then show your QR code when you meet.");
            show(binding.whatsappButton, v -> openChat(mine.finderPhone));
            show(binding.handoverButton, v -> startActivity(new Intent(this, QrDisplayActivity.class)
                    .putExtra(QrDisplayActivity.EXTRA_CONTENT, QrUtils.handoverContent(mine.claimId, mine.handoverCode))
                    .putExtra(QrDisplayActivity.EXTRA_TITLE, item.title)
                    .putExtra(QrDisplayActivity.EXTRA_NOTE, "Let the finder scan this when you receive the item")));
        } else if (!open) {
            message("Someone else has claimed this item.");
        } else if (mine != null && Claim.PENDING.equals(mine.status)) {
            message("Claim sent. Waiting for the finder to decide.");
        } else {
            if (mine != null) message("Your last claim was rejected. You can try again.");
            show(binding.claimButton, v -> showClaimDialog());
        }
    }

    private void show(View button, View.OnClickListener listener) {
        button.setVisibility(View.VISIBLE);
        button.setOnClickListener(listener);
    }

    private void message(String text) {
        binding.messageText.setVisibility(View.VISIBLE);
        binding.messageText.setText(text);
    }

    private void openChat(String phone) {
        PhoneUtils.openWhatsApp(this, phone, "Hi, I'm contacting you from Find-It about \"" + item.title + "\".");
    }

    // ---------------------------------------------------------------- Tindakan owner

    private void showClaimDialog() {
        DialogClaimBinding form = DialogClaimBinding.inflate(getLayoutInflater());
        form.questionText.setText(item.secretQuestion);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Claim this item")
                .setView(form.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send claim", null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String answer = form.answerInput.getText().toString().trim();
            if (answer.isEmpty()) {
                form.answerLayout.setError("Enter your answer");
                return;
            }
            dialog.dismiss();
            sendClaim(answer);
        });
    }

    private void sendClaim(String answer) {
        Db.loadMe(me -> {
            if (me == null) {
                toast("Could not load your profile. Check your internet.");
                return;
            }
            DatabaseReference ref = Db.claims().push();
            Claim claim = new Claim();
            claim.claimId = ref.getKey();
            claim.itemId = itemId;
            claim.itemTitle = item.title;
            claim.claimantId = Db.uid();
            claim.claimantName = me.name;
            claim.claimantPhone = me.phoneNumber;
            claim.finderId = item.postedBy;
            claim.answerGiven = answer;
            claim.status = Claim.PENDING;
            claim.handoverCode = UUID.randomUUID().toString();
            claim.createdAt = System.currentTimeMillis();
            ref.setValue(claim)
                    .addOnFailureListener(e -> toast("Could not send the claim: " + e.getMessage()))
                    .addOnSuccessListener(unused -> {
                        toast("Claim sent");
                        Notifier.send(item.postedBy, "New claim", me.name + " claimed \"" + item.title + "\"", itemId);
                    });
        });
    }

    // ---------------------------------------------------------------- Tindakan finder

    private void approve(Claim chosen) {
        Db.loadMe(me -> {
            if (me == null) {
                toast("Could not load your profile. Check your internet.");
                return;
            }
            // Semua perubahan dihantar serentak: berjaya semua atau gagal semua
            Map<String, Object> updates = new HashMap<>();
            updates.put("claims/" + chosen.claimId + "/status", Claim.APPROVED);
            updates.put("claims/" + chosen.claimId + "/finderName", me.name);
            updates.put("claims/" + chosen.claimId + "/finderPhone", me.phoneNumber);
            updates.put("items/" + itemId + "/status", Item.CLAIMED);
            List<Claim> others = new ArrayList<>();
            for (Claim claim : claims) {
                if (!claim.claimId.equals(chosen.claimId) && Claim.PENDING.equals(claim.status)) {
                    updates.put("claims/" + claim.claimId + "/status", Claim.REJECTED);
                    others.add(claim);
                }
            }
            Db.root().updateChildren(updates)
                    .addOnFailureListener(e -> toast("Could not approve: " + e.getMessage()))
                    .addOnSuccessListener(unused -> {
                        Notifier.send(chosen.claimantId, "Claim approved",
                                "You can now contact the finder of \"" + item.title + "\"", itemId);
                        Notifier.send(Db.uid(), "WhatsApp unlocked",
                                "You can now contact " + chosen.claimantName + " about \"" + item.title + "\"", itemId);
                        for (Claim claim : others) notifyRejected(claim);
                    });
        });
    }

    private void reject(Claim claim) {
        Db.claims().child(claim.claimId).child("status").setValue(Claim.REJECTED)
                .addOnFailureListener(e -> toast("Could not reject: " + e.getMessage()))
                .addOnSuccessListener(unused -> notifyRejected(claim));
    }

    private void notifyRejected(Claim claim) {
        Notifier.send(claim.claimantId, "Claim rejected",
                "Your claim for \"" + item.title + "\" was not approved", itemId);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete this post?")
                .setMessage("This also deletes its claims and cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("items/" + itemId, null);
                    for (Claim claim : claims) updates.put("claims/" + claim.claimId, null);
                    // Selepas dipadam, itemListener akan tutup skrin ni
                    Db.root().updateChildren(updates)
                            .addOnFailureListener(e -> toast("Could not delete: " + e.getMessage()));
                })
                .show();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
