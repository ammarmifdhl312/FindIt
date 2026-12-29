package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.uitm.findit.databinding.DialogProfileBinding;
import com.uitm.findit.databinding.FragmentProfileBinding;
import com.uitm.findit.model.User;
import com.uitm.findit.util.Db;
import com.uitm.findit.util.PhoneUtils;

import java.util.HashMap;
import java.util.Map;

/** Profile, senarai post, claim, QR tag dan logout. */
public class ProfileFragment extends Fragment {
    private FragmentProfileBinding binding;
    private User me;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        binding.editButton.setOnClickListener(v -> editProfile());
        binding.postsButton.setOnClickListener(v -> openList(MyListActivity.MODE_POSTS));
        binding.claimsButton.setOnClickListener(v -> openList(MyListActivity.MODE_CLAIMS));
        binding.tagsButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), MyTagsActivity.class)));
        binding.logoutButton.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log out?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", (dialog, which) -> logout())
                .show());
        loadProfile();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void loadProfile() {
        Db.loadMe(user -> {
            if (binding == null) return;
            me = user;
            if (user == null) {
                binding.nameText.setText("Could not load your profile");
                return;
            }
            binding.nameText.setText(user.name);
            binding.avatarText.setText(user.name.substring(0, 1).toUpperCase());
            binding.emailText.setText(user.email);
            binding.phoneText.setText("+" + user.phoneNumber);
        });
    }

    private void openList(String mode) {
        startActivity(new Intent(requireContext(), MyListActivity.class).putExtra(MyListActivity.EXTRA_MODE, mode));
    }

    private void editProfile() {
        if (me == null) return;
        DialogProfileBinding form = DialogProfileBinding.inflate(getLayoutInflater());
        form.nameInput.setText(me.name);
        form.phoneInput.setText("+" + me.phoneNumber);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Edit profile")
                .setView(form.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .show();
        // Dipasang selepas show() supaya dialog tak tertutup kalau input salah
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = form.nameInput.getText().toString().trim();
            String phone = PhoneUtils.normalise(form.phoneInput.getText().toString());
            form.nameLayout.setError(name.isEmpty() ? "Enter your name" : null);
            form.phoneLayout.setError(phone == null ? "Enter a valid phone number" : null);
            if (name.isEmpty() || phone == null) return;
            Map<String, Object> updates = new HashMap<>();
            updates.put("name", name);
            updates.put("phoneNumber", phone);
            Db.users().child(Db.uid()).updateChildren(updates)
                    .addOnSuccessListener(unused -> loadProfile())
                    .addOnFailureListener(e -> {
                        if (isAdded()) Toast.makeText(requireContext(), "Could not save", Toast.LENGTH_LONG).show();
                    });
            dialog.dismiss();
        });
    }

    /** Buang token dulu supaya phone ni tak terima push untuk akaun yang dah logout. */
    private void logout() {
        binding.logoutButton.setEnabled(false);
        Task<Void> removeToken = Db.users().child(Db.uid()).child("fcmToken").removeValue();
        View root = binding.getRoot();
        Runnable signOut = () -> {
            if (Db.uid() == null || !isAdded()) return;
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        };
        removeToken.addOnCompleteListener(task -> signOut.run());
        root.postDelayed(signOut, 3000); // tetap logout kalau tiada internet
    }
}
