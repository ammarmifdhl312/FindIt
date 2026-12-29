package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.uitm.findit.databinding.ActivityRegisterBinding;
import com.uitm.findit.model.User;
import com.uitm.findit.push.FindItMessagingService;
import com.uitm.findit.util.Db;
import com.uitm.findit.util.PhoneUtils;

import java.util.Locale;

public class RegisterActivity extends AppCompatActivity {
    /** Skop report: komuniti UiTM sahaja. Tukar ke false kalau nak terima semua email. */
    private static final boolean UITM_EMAIL_ONLY = true;

    private ActivityRegisterBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.registerButton.setOnClickListener(v -> register());
        binding.loginButton.setOnClickListener(v -> finish());
    }

    private void register() {
        String name = binding.nameInput.getText().toString().trim();
        String email = binding.emailInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        String phone = PhoneUtils.normalise(binding.phoneInput.getText().toString());
        String password = binding.passwordInput.getText().toString();
        String confirm = binding.confirmInput.getText().toString();

        String emailError = null;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailError = "Enter a valid email";
        } else if (UITM_EMAIL_ONLY && !email.endsWith("@uitm.edu.my") && !email.endsWith(".uitm.edu.my")) {
            emailError = "Use your UiTM email";
        }

        binding.nameLayout.setError(name.isEmpty() ? "Enter your name" : null);
        binding.emailLayout.setError(emailError);
        binding.phoneLayout.setError(phone == null ? "Enter a valid phone number, e.g. 0123456789" : null);
        binding.passwordLayout.setError(password.length() < 6 ? "Use at least 6 characters" : null);
        binding.confirmLayout.setError(password.equals(confirm) ? null : "Passwords do not match");
        if (name.isEmpty() || emailError != null || phone == null
                || password.length() < 6 || !password.equals(confirm)) return;

        setLoading(true);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> saveProfile(result.getUser(), name, email, phone))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast(e instanceof FirebaseAuthUserCollisionException
                            ? "This email is already registered" : "Sign up failed: " + e.getMessage());
                });
    }

    private void saveProfile(FirebaseUser account, String name, String email, String phone) {
        User user = new User();
        user.userId = account.getUid();
        user.name = name;
        user.email = email;
        user.phoneNumber = phone;
        user.createdAt = System.currentTimeMillis();

        Db.users().child(user.userId).setValue(user)
                .addOnSuccessListener(unused -> {
                    FindItMessagingService.registerToken();
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    // Profile gagal disimpan: buang akaun tadi supaya user boleh cuba daftar semula
                    account.delete();
                    setLoading(false);
                    toast("Could not save your profile: " + e.getMessage());
                });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.registerButton.setEnabled(!loading);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
