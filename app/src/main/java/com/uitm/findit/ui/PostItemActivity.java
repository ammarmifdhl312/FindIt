package com.uitm.findit.ui;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.firebase.database.DatabaseReference;
import com.uitm.findit.R;
import com.uitm.findit.databinding.ActivityPostItemBinding;
import com.uitm.findit.model.Item;
import com.uitm.findit.model.User;
import com.uitm.findit.util.DateUtils;
import com.uitm.findit.util.Db;
import com.uitm.findit.util.HashUtils;
import com.uitm.findit.util.ImageUtils;
import com.uitm.findit.util.LocationHelper;
import com.uitm.findit.util.MatchFinder;

import java.io.File;
import java.io.IOException;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Buat post baru, atau edit post sedia ada kalau EXTRA_ITEM_ID diberi. */
public class PostItemActivity extends AppCompatActivity {
    public static final String EXTRA_ITEM_ID = "itemId";
    public static final String EXTRA_PREFILL_TITLE = "prefillTitle";
    public static final String EXTRA_PREFILL_CATEGORY = "prefillCategory";

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private ActivityPostItemBinding binding;
    private Uri cameraUri;
    private Uri photoUri;          // gambar baru yang dipilih
    private Item editing;          // null = post baru
    private Double latitude;
    private Double longitude;
    private long date = System.currentTimeMillis();

    private final ActivityResultLauncher<Uri> takePicture =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success) showPhoto(cameraUri);
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPicture =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) showPhoto(uri);
            });

    private final ActivityResultLauncher<String> cameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) openCamera();
                else toast("Camera permission is needed to take a photo");
            });

    private final ActivityResultLauncher<String[]> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> {
                if (LocationHelper.hasPermission(this)) readGps();
                else toast("Location permission denied. Use 'Pick on map' instead.");
            });

    private final ActivityResultLauncher<Intent> pickLocation =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() == RESULT_OK && data != null) {
                    setLocation(data.getDoubleExtra(PickLocationActivity.EXTRA_LAT, 0),
                            data.getDoubleExtra(PickLocationActivity.EXTRA_LNG, 0));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPostItemBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.typeGroup.addOnButtonCheckedListener((group, id, checked) -> updateSecretVisibility());
        binding.cameraButton.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                cameraPermission.launch(Manifest.permission.CAMERA);
            }
        });
        binding.galleryButton.setOnClickListener(v -> pickPicture.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        binding.gpsButton.setOnClickListener(v -> {
            if (LocationHelper.hasPermission(this)) readGps();
            else locationPermission.launch(LocationHelper.PERMISSIONS);
        });
        binding.mapButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, PickLocationActivity.class);
            if (latitude != null) {
                intent.putExtra(PickLocationActivity.EXTRA_LAT, latitude.doubleValue());
                intent.putExtra(PickLocationActivity.EXTRA_LNG, longitude.doubleValue());
            }
            pickLocation.launch(intent);
        });
        binding.dateButton.setOnClickListener(v -> pickDate());
        binding.saveButton.setOnClickListener(v -> save());

        String itemId = getIntent().getStringExtra(EXTRA_ITEM_ID);
        setTitle(itemId == null ? "Post an item" : "Edit post");
        if (savedInstanceState != null) restore(savedInstanceState);
        else applyPrefill();
        showDate();
        updateSecretVisibility();

        if (itemId != null) loadForEdit(itemId, savedInstanceState == null);
        else if (savedInstanceState == null && LocationHelper.hasPermission(this)) readGps();
    }

    private void applyPrefill() {
        String title = getIntent().getStringExtra(EXTRA_PREFILL_TITLE);
        if (title == null) return;
        binding.titleInput.setText(title);
        selectCategory(getIntent().getStringExtra(EXTRA_PREFILL_CATEGORY));
        binding.typeGroup.check(R.id.type_found);
    }

    private void loadForEdit(String itemId, boolean fillForm) {
        setLoading(true);
        Db.items().child(itemId).get()
                .addOnFailureListener(e -> {
                    toast("Could not load the post");
                    finish();
                })
                .addOnSuccessListener(snapshot -> {
                    editing = snapshot.getValue(Item.class);
                    if (editing == null) {
                        toast("This post was deleted");
                        finish();
                        return;
                    }
                    setLoading(false);
                    // Jenis tak boleh ditukar selepas post dibuat
                    binding.typeGroup.check(Item.LOST.equals(editing.type) ? R.id.type_lost : R.id.type_found);
                    binding.typeLost.setEnabled(false);
                    binding.typeFound.setEnabled(false);
                    binding.answerLayout.setHelperText("Leave empty to keep the current answer");
                    if (photoUri == null && editing.photoBase64 != null) {
                        binding.photo.setImageBitmap(ImageUtils.base64ToBitmap(editing.photoBase64, 1));
                    }
                    if (!fillForm) return;
                    binding.titleInput.setText(editing.title);
                    binding.descriptionInput.setText(editing.description);
                    binding.questionInput.setText(editing.secretQuestion);
                    selectCategory(editing.category);
                    setLocation(editing.latitude, editing.longitude);
                    date = editing.dateReported;
                    showDate();
                });
    }

    // ---------------------------------------------------------------- Gambar

    private void openCamera() {
        File folder = new File(getCacheDir(), "images");
        if (!folder.exists() && !folder.mkdirs()) {
            toast("Could not prepare the camera");
            return;
        }
        File file = new File(folder, "photo_" + System.currentTimeMillis() + ".jpg");
        cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
        try {
            takePicture.launch(cameraUri);
        } catch (ActivityNotFoundException e) {
            toast("No camera app found");
        }
    }

    private void showPhoto(Uri uri) {
        photoUri = uri;
        binding.photo.setImageURI(uri);
    }

    // ---------------------------------------------------------------- Lokasi dan tarikh

    private void readGps() {
        binding.locationText.setText("Getting GPS location...");
        LocationHelper.getCurrent(this, location -> {
            if (location != null) {
                setLocation(location.getLatitude(), location.getLongitude());
            } else {
                binding.locationText.setText("No location yet. Turn on GPS or pick on the map.");
            }
        });
    }

    private void setLocation(double lat, double lng) {
        latitude = lat;
        longitude = lng;
        binding.locationText.setText(String.format(Locale.ENGLISH, "Location: %.5f, %.5f", lat, lng));
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(date);
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            c.set(year, month, day);
            date = Math.min(c.getTimeInMillis(), System.currentTimeMillis());
            showDate();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void showDate() {
        binding.dateButton.setText("Date: " + DateUtils.format(date));
    }

    // ---------------------------------------------------------------- Simpan

    private boolean isFound() {
        return binding.typeGroup.getCheckedButtonId() == R.id.type_found;
    }

    /** Soalan rahsia hanya untuk item yang dijumpai. */
    private void updateSecretVisibility() {
        binding.secretSection.setVisibility(isFound() ? View.VISIBLE : View.GONE);
    }

    private void save() {
        String title = binding.titleInput.getText().toString().trim();
        String description = binding.descriptionInput.getText().toString().trim();
        String question = binding.questionInput.getText().toString().trim();
        String answer = binding.answerInput.getText().toString().trim();
        boolean found = isFound();
        boolean hasPhoto = photoUri != null || (editing != null && editing.photoBase64 != null);
        boolean needAnswer = found && (editing == null || editing.secretAnswer == null);

        binding.titleLayout.setError(title.isEmpty() ? "Enter a title" : null);
        binding.descriptionLayout.setError(description.isEmpty() ? "Enter a description" : null);
        binding.questionLayout.setError(found && question.isEmpty() ? "Set a question only the owner can answer" : null);
        binding.answerLayout.setError(needAnswer && answer.isEmpty() ? "Enter the answer" : null);
        if (title.isEmpty() || description.isEmpty() || (found && question.isEmpty())
                || (needAnswer && answer.isEmpty())) return;
        if (found && !hasPhoto) {
            toast("Take a photo of the item");
            return;
        }
        if (latitude == null) {
            toast("Add a location first");
            return;
        }

        setLoading(true);
        Db.loadMe(me -> {
            if (isDestroyed()) return;
            if (me == null) {
                setLoading(false);
                toast("Could not load your profile. Check your internet.");
                return;
            }
            // Kecilkan gambar di background thread supaya UI tak hang
            background.execute(() -> {
                try {
                    String photo = photoUri == null ? null : ImageUtils.uriToBase64(this, photoUri);
                    runOnUiThread(() -> {
                        if (editing == null) create(me, title, description, question, answer, photo);
                        else update(title, description, question, answer, photo);
                    });
                } catch (IOException e) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        toast("Could not read the photo. Try another one.");
                    });
                }
            });
        });
    }

    private void create(User me, String title, String description, String question, String answer, String photo) {
        DatabaseReference ref = Db.items().push();
        Item item = new Item();
        item.itemId = ref.getKey();
        item.postedBy = Db.uid();
        item.postedByName = me.name;
        item.type = isFound() ? Item.FOUND : Item.LOST;
        item.category = binding.categorySpinner.getSelectedItem().toString();
        item.title = title;
        item.description = description;
        item.photoBase64 = photo;
        item.latitude = latitude;
        item.longitude = longitude;
        item.dateReported = date;
        item.createdAt = System.currentTimeMillis();
        item.status = Item.OPEN;
        if (isFound()) {
            item.secretQuestion = question;
            item.secretAnswer = HashUtils.hashAnswer(item.itemId, answer);
        }
        ref.setValue(item)
                .addOnSuccessListener(unused -> {
                    MatchFinder.notifyMatches(item);
                    toast("Posted");
                    finish();
                })
                .addOnFailureListener(e -> saveFailed(e.getMessage()));
    }

    private void update(String title, String description, String question, String answer, String photo) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("title", title);
        updates.put("description", description);
        updates.put("category", binding.categorySpinner.getSelectedItem().toString());
        updates.put("latitude", latitude);
        updates.put("longitude", longitude);
        updates.put("dateReported", date);
        if (photo != null) updates.put("photoBase64", photo);
        if (isFound()) {
            updates.put("secretQuestion", question);
            if (!answer.isEmpty()) updates.put("secretAnswer", HashUtils.hashAnswer(editing.itemId, answer));
        }
        Db.items().child(editing.itemId).updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    toast("Post updated");
                    finish();
                })
                .addOnFailureListener(e -> saveFailed(e.getMessage()));
    }

    private void saveFailed(String reason) {
        setLoading(false);
        toast("Could not save: " + reason);
    }

    // ---------------------------------------------------------------- Bantuan

    private void selectCategory(String category) {
        String[] categories = getResources().getStringArray(R.array.categories);
        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equals(category)) binding.categorySpinner.setSelection(i);
        }
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.saveButton.setEnabled(!loading);
    }

    /** App kamera boleh menyebabkan Android tutup skrin ni, jadi simpan apa yang dah diisi. */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putParcelable("cameraUri", cameraUri);
        out.putParcelable("photoUri", photoUri);
        out.putLong("date", date);
        if (latitude != null) {
            out.putDouble("lat", latitude);
            out.putDouble("lng", longitude);
        }
    }

    private void restore(Bundle state) {
        cameraUri = state.getParcelable("cameraUri");
        Uri photo = state.getParcelable("photoUri");
        if (photo != null) showPhoto(photo);
        date = state.getLong("date");
        if (state.containsKey("lat")) setLocation(state.getDouble("lat"), state.getDouble("lng"));
    }

    @Override
    protected void onDestroy() {
        background.shutdown();
        super.onDestroy();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
