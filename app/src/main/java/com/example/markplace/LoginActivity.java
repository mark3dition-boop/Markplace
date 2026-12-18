package com.example.markplace;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private TextView tvUsernameError, tvPasswordError;
    private Button btnLogin, btnGoToRegister;
    private SessionManager sessionManager;

    // Simulasi proteksi bruteforce (HTTP 429): maks 5x gagal -> kunci 5 menit
    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCKOUT_DURATION_MS = 5 * 60 * 1000L;
    private static final Map<String, Integer> failedAttempts = new HashMap<>();
    private static final Map<String, Long> lockoutUntil = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (sessionManager.isLoggedIn()) {
            navigateToHome();
            return;
        }

        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        tvUsernameError = findViewById(R.id.tvUsernameError);
        tvPasswordError = findViewById(R.id.tvPasswordError);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoToRegister = findViewById(R.id.btnGoToRegister);

        // Hapus pesan error saat user mulai mengetik
        etUsername.addTextChangedListener(new SimpleTextWatcher(() -> clearError(tvUsernameError)));
        etPassword.addTextChangedListener(new SimpleTextWatcher(() -> clearError(tvPasswordError)));

        btnLogin.setOnClickListener(v -> handleLogin());

        btnGoToRegister.setOnClickListener(v -> {
            // TODO: Ganti setelah RegisterActivity dibuat
            // startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            Toast.makeText(this, "Membuka halaman Register", Toast.LENGTH_SHORT).show();
        });
    }

    private void handleLogin() {
        String username = etUsername.getText().toString().trim();
        etUsername.setText(username);
        String password = etPassword.getText().toString();

        boolean isValid = true;
        if (username.isEmpty()) {
            showError(tvUsernameError, "Username wajib diisi.");
            isValid = false;
        }
        if (password.isEmpty()) {
            showError(tvPasswordError, "Password wajib diisi.");
            isValid = false;
        }
        if (!isValid) return;

        String key = username.toLowerCase();
        long now = System.currentTimeMillis();

        // Cek status lockout (simulasi HTTP 429)
        if (lockoutUntil.containsKey(key)) {
            long end = lockoutUntil.get(key);
            if (end > now) {
                Toast.makeText(this, "Terlalu banyak percobaan gagal. Coba lagi dalam 5 menit.", Toast.LENGTH_LONG).show();
                return;
            } else {
                lockoutUntil.remove(key);
                failedAttempts.remove(key);
            }
        }

        // Simulasi autentikasi dummy (nanti diganti panggilan Retrofit ke POST /api/v1/auth/login)
        boolean isAuthenticated = username.equalsIgnoreCase("mark_binus") && password.equals("123456");

        if (isAuthenticated) {
            failedAttempts.remove(key);
            lockoutUntil.remove(key);
            sessionManager.saveSession("dummy_jwt_token", username, "Mark Binus");
            Toast.makeText(this, "Login berhasil!", Toast.LENGTH_SHORT).show();
            navigateToHome();
        } else {
            int count = failedAttempts.getOrDefault(key, 0) + 1;
            failedAttempts.put(key, count);

            if (count >= MAX_ATTEMPTS) {
                lockoutUntil.put(key, now + LOCKOUT_DURATION_MS);
                Toast.makeText(this, "Terlalu banyak percobaan gagal. Akun dikunci sementara selama 5 menit.", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Username atau password salah", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void navigateToHome() {
        // TODO: Ganti setelah MainActivity (Dashboard) dibuat
        // startActivity(new Intent(LoginActivity.this, MainActivity.class));
        // finish();
        Toast.makeText(this, "Navigasi ke Home Dashboard", Toast.LENGTH_SHORT).show();
    }

    private void showError(TextView tv, String message) {
        tv.setText(message);
        tv.setVisibility(View.VISIBLE);
    }

    private void clearError(TextView tv) {
        tv.setText("");
        tv.setVisibility(View.GONE);
    }

    private static class SimpleTextWatcher implements TextWatcher {
        private final Runnable onChanged;
        SimpleTextWatcher(Runnable onChanged) { this.onChanged = onChanged; }
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { onChanged.run(); }
        @Override public void afterTextChanged(Editable s) {}
    }
}