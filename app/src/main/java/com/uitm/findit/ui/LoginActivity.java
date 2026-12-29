package com.uitm.findit.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.uitm.findit.databinding.ActivityLoginBinding;
import com.uitm.findit.push.FindItMessagingService;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.loginButton.setOnClickListener(v -> login());
        binding.forgotButton.setOnClickListener(v -> resetPassword());
        binding.registerButton.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    /** Pulangkan email kalau format betul, atau null dan paparkan error. */
    private String readEmail() {
        String email = binding.emailInput.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.emailLayout.setError("Enter a valid email");
            return null;
        }
        binding.emailLayout.setError(null);
        return email;
    }

    private void login() {
        String email = readEmail();
        String password = binding.passwordInput.getText().toString();
        binding.passwordLayout.setError(password.isEmpty() ? "Enter your password" : null);
        if (email == null || password.isEmpty()) return;

        setLoading(true);
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FindItMessagingService.registerToken();
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast(e instanceof FirebaseNetworkException
                            ? "No internet connection" : "Login failed. Check your email and password.");
                });
    }

    private void resetPassword() {
        String email = readEmail();
        if (email == null) return;
        FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> toast("If this account exists, a reset link was sent to " + email))
                .addOnFailureListener(e -> toast("Could not send the reset email. Try again."));
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.loginButton.setEnabled(!loading);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
