package com.uitm.findit.ui;

import android.content.Intent;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.zxing.client.android.Intents;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import com.uitm.findit.R;
import com.uitm.findit.databinding.ActivityMainBinding;
import com.uitm.findit.model.Claim;
import com.uitm.findit.model.Item;
import com.uitm.findit.model.QrTag;
import com.uitm.findit.push.FindItMessagingService;
import com.uitm.findit.util.Db;
import com.uitm.findit.util.LocationHelper;
import com.uitm.findit.util.Notifier;
import com.uitm.findit.util.QrUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Skrin utama: bottom navigation Home, Map, Post, Scan dan Profile. Logik scan QR pun di sini. */
public class MainActivity extends AppCompatActivity {
    private static final String KEY_TAB = "tab";
    private static final int[] TABS = {R.id.nav_home, R.id.nav_map, R.id.nav_profile};

    private ActivityMainBinding binding;
    private int currentTab = R.id.nav_home;
    private QrTag scannedTag;

    private final ActivityResultLauncher<ScanOptions> scanner =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() != null) {
                    handleQr(result.getContents());
                } else if (result.getOriginalIntent() != null
                        && result.getOriginalIntent().hasExtra(Intents.Scan.MISSING_CAMERA_PERMISSION)) {
                    toast("Camera permission is needed to scan QR codes");
                }
            });

    private final ActivityResultLauncher<String[]> tagLocationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> locateTag());

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Db.uid() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState != null) currentTab = savedInstanceState.getInt(KEY_TAB, R.id.nav_home);
        showTab(currentTab);

        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_post) {
                startActivity(new Intent(this, PostItemActivity.class));
                return false; // jangan highlight, Post ialah skrin berasingan
            }
            if (id == R.id.nav_scan) {
                startScan();
                return false;
            }
            showTab(id);
            return true;
        });

        FindItMessagingService.registerToken();
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch("android.permission.POST_NOTIFICATIONS");
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, currentTab);
    }

    /** Fragment disembunyi, bukan dibuang, supaya filter dan kedudukan peta kekal. */
    private void showTab(int tabId) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        for (int id : TABS) {
            Fragment fragment = getSupportFragmentManager().findFragmentByTag("tab" + id);
            if (id == tabId) {
                if (fragment == null) transaction.add(R.id.fragment_container, createFragment(id), "tab" + id);
                else transaction.show(fragment);
            } else if (fragment != null) {
                transaction.hide(fragment);
            }
        }
        transaction.commit();
        currentTab = tabId;
        setTitle(tabId == R.id.nav_map ? "Map" : tabId == R.id.nav_profile ? "Profile" : "Find-It");
    }

    private Fragment createFragment(int tabId) {
        if (tabId == R.id.nav_map) return new MapFragment();
        if (tabId == R.id.nav_profile) return new ProfileFragment();
        return new HomeFragment();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_notifications) {
            startActivity(new Intent(this, NotificationsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------------------------------------------------------------- Scan QR

    private void startScan() {
        ScanOptions options = new ScanOptions();
        options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
        options.setPrompt("Scan a Find-It tag or the owner's handover QR");
        options.setBeepEnabled(false);
        options.setOrientationLocked(true);
        scanner.launch(options);
    }

    private void handleQr(String content) {
        if (content.startsWith(QrUtils.TAG_PREFIX)) {
            String tagId = content.substring(QrUtils.TAG_PREFIX.length());
            if (isValidKey(tagId)) {
                handleTag(tagId);
                return;
            }
        } else if (content.startsWith(QrUtils.HANDOVER_PREFIX)) {
            String[] parts = content.substring(QrUtils.HANDOVER_PREFIX.length()).split(":");
            if (parts.length == 2 && isValidKey(parts[0])) {
                handleHandover(parts[0], parts[1]);
                return;
            }
        }
        toast("This is not a Find-It QR code");
    }

    /** Key Firebase tak boleh ada simbol . # $ [ ] / */
    private static boolean isValidKey(String key) {
        return key.matches("[A-Za-z0-9_-]+");
    }

    /** Handover: finder scan QR owner, item ditanda "returned". */
    private void handleHandover(String claimId, String code) {
        Db.claims().child(claimId).get()
                .addOnFailureListener(e -> toast("QR not valid for your account, or no internet"))
                .addOnSuccessListener(snapshot -> {
                    Claim claim = snapshot.getValue(Claim.class);
                    if (claim == null || !Db.uid().equals(claim.finderId)
                            || !Claim.APPROVED.equals(claim.status) || !code.equals(claim.handoverCode)) {
                        toast("Invalid handover QR. Ask the owner to show it again.");
                        return;
                    }
                    Db.items().child(claim.itemId).child("status").setValue(Item.RETURNED)
                            .addOnFailureListener(e -> toast("Could not update the item"))
                            .addOnSuccessListener(unused -> {
                                Notifier.send(claim.claimantId, "Item returned",
                                        "\"" + claim.itemTitle + "\" was marked as returned", claim.itemId);
                                new MaterialAlertDialogBuilder(this)
                                        .setTitle("Item returned")
                                        .setMessage("\"" + claim.itemTitle + "\" is back with its owner. Thank you!")
                                        .setPositiveButton("OK", null)
                                        .show();
                            });
                });
    }

    /** QR tag: kenal pasti owner, kemudian maklumkan dia. */
    private void handleTag(String tagId) {
        Db.qrTags().child(tagId).get()
                .addOnFailureListener(e -> toast("Could not read the tag. Check your internet."))
                .addOnSuccessListener(snapshot -> {
                    QrTag tag = snapshot.getValue(QrTag.class);
                    if (tag == null) {
                        toast("This tag is no longer active");
                        return;
                    }
                    if (Db.uid().equals(tag.ownerId)) {
                        toast("This is your own tag: " + tag.label);
                        return;
                    }
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(tag.label)
                            .setMessage("This item belongs to " + tag.ownerName + ". Notify the owner that you found it? "
                                    + "Your location and phone number will be shared with the owner.")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Notify owner", (dialog, which) -> {
                                scannedTag = tag;
                                if (LocationHelper.hasPermission(this)) locateTag();
                                else tagLocationPermission.launch(LocationHelper.PERMISSIONS);
                            })
                            .show();
                });
    }

    private void locateTag() {
        QrTag tag = scannedTag;
        scannedTag = null;
        if (tag == null) return;
        if (!LocationHelper.hasPermission(this)) {
            toast("Location permission is needed to tell the owner where the item is");
            return;
        }
        toast("Getting your location...");
        LocationHelper.getCurrent(this, location -> {
            if (location == null) toast("Turn on GPS and scan again");
            else saveTaggedItem(tag, location);
        });
    }

    /** Owner dah dikenal pasti melalui tag, jadi claim terus "approved" (ikut flowchart). */
    private void saveTaggedItem(QrTag tag, Location location) {
        Db.loadMe(me -> {
            if (me == null) {
                toast("Could not load your profile");
                return;
            }
            long now = System.currentTimeMillis();

            Item item = new Item();
            item.itemId = Db.items().push().getKey();
            item.postedBy = Db.uid();
            item.postedByName = me.name;
            item.tagId = tag.tagId;
            item.type = Item.FOUND;
            item.category = "Others";
            item.title = tag.label;
            item.description = "Found by scanning a Find-It QR tag";
            item.latitude = location.getLatitude();
            item.longitude = location.getLongitude();
            item.dateReported = now;
            item.createdAt = now;
            item.status = Item.CLAIMED;

            Claim claim = new Claim();
            claim.claimId = Db.claims().push().getKey();
            claim.itemId = item.itemId;
            claim.itemTitle = item.title;
            claim.tagId = tag.tagId;
            claim.claimantId = tag.ownerId;
            claim.claimantName = tag.ownerName;
            claim.claimantPhone = tag.ownerPhone;
            claim.finderId = Db.uid();
            claim.finderName = me.name;
            claim.finderPhone = me.phoneNumber;
            claim.answerGiven = "Verified by QR tag";
            claim.status = Claim.APPROVED;
            claim.handoverCode = UUID.randomUUID().toString();
            claim.createdAt = now;

            Map<String, Object> updates = new HashMap<>();
            updates.put("items/" + item.itemId, item);
            updates.put("claims/" + claim.claimId, claim);
            Db.root().updateChildren(updates)
                    .addOnFailureListener(e -> toast("Could not notify the owner: " + e.getMessage()))
                    .addOnSuccessListener(unused -> {
                        Notifier.send(tag.ownerId, "Your item was found",
                                me.name + " scanned the tag on \"" + tag.label + "\"", item.itemId);
                        Intent intent = new Intent(this, ItemDetailActivity.class);
                        intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.itemId);
                        startActivity(intent);
                    });
        });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
