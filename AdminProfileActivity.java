package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.SwitchCompat;
import androidx.biometric.BiometricManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminProfileActivity extends AppCompatActivity {

    private TextView tvAdminName, tvAdminEmail, tvAdminRole;
    private SwitchCompat switchDarkMode, switchBiometric;
    private AppCompatButton btnChangePassword, btnLogOut;
    private ImageButton btnBack;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private boolean isInitializing = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        loadAdminProfile();
        loadThemeSetting();
        setupClickListeners();
        isInitializing = false;
    }

    private void initViews() {
        tvAdminName       = findViewById(R.id.tvAdminName);
        tvAdminEmail      = findViewById(R.id.tvAdminEmail);
        tvAdminRole       = findViewById(R.id.tvAdminRole);
        switchDarkMode    = findViewById(R.id.switchDarkMode);
        switchBiometric   = findViewById(R.id.switchBiometric);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnLogOut         = findViewById(R.id.btnLogOut);
        btnBack           = findViewById(R.id.btnBack);
    }

    private void loadAdminProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String fullName = document.getString("fullName");
                        String email    = document.getString("email");
                        String role     = document.getString("role");

                        tvAdminName.setText(fullName != null ? fullName : "Admin");
                        tvAdminEmail.setText(email != null ? email : "N/A");
                        tvAdminRole.setText(role != null ?
                                Character.toUpperCase(role.charAt(0)) + role.substring(1) : "Admin");
                    }
                })
                .addOnFailureListener(e ->
                        ToastHelper.show(this, "Error loading profile: " + e.getMessage(),
                                Toast.LENGTH_SHORT));
    }

    private void loadThemeSetting() {
        boolean darkModeEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                .getBoolean("dark_mode_enabled", false);
        switchDarkMode.setChecked(darkModeEnabled);

        boolean biometricEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                .getBoolean("biometric_enabled", false);
        switchBiometric.setChecked(biometricEnabled);

        // Disable toggle if device doesn't support biometric
        BiometricManager bm = BiometricManager.from(this);
        if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                != BiometricManager.BIOMETRIC_SUCCESS) {
            switchBiometric.setEnabled(false);
        }
    }

    private void setupClickListeners() {

        // Dark mode toggle
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isInitializing) return;
            ThemeHelper.setDarkMode(this, isChecked);
            ToastHelper.show(this,
                    isChecked ? "Dark mode enabled" : "Light mode enabled",
                    Toast.LENGTH_SHORT);
        });

        // Biometric toggle
        switchBiometric.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isInitializing) return;

            getSharedPreferences("settings", MODE_PRIVATE)
                    .edit()
                    .putBoolean("biometric_enabled", isChecked)
                    .apply();

            if (!isChecked) {
                // Clear saved credentials when biometric is disabled
                getSharedPreferences("secure_prefs", MODE_PRIVATE)
                        .edit()
                        .remove("saved_email")
                        .remove("saved_password")
                        .apply();
            }

            ToastHelper.show(this,
                    isChecked ? "Fingerprint login enabled" : "Fingerprint login disabled",
                    Toast.LENGTH_SHORT);
        });

        // Change Password
        btnChangePassword.setOnClickListener(v -> {
            FirebaseUser user = mAuth.getCurrentUser();
            if (user == null || user.getEmail() == null) return;

            new AlertDialog.Builder(this)
                    .setTitle("Change Password")
                    .setMessage("A password reset email will be sent to:\n" + user.getEmail())
                    .setPositiveButton("Send", (dialog, which) -> {
                        mAuth.sendPasswordResetEmail(user.getEmail())
                                .addOnSuccessListener(unused ->
                                        ToastHelper.show(this,
                                                "Password reset email sent to " + user.getEmail(),
                                                Toast.LENGTH_LONG))
                                .addOnFailureListener(e ->
                                        ToastHelper.show(this,
                                                "Failed: " + e.getMessage(),
                                                Toast.LENGTH_LONG));
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // Log Out
        btnLogOut.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Log Out")
                    .setMessage("Are you sure you want to log out?")
                    .setPositiveButton("Log Out", (dialog, which) -> {
                        // Only clear saved credentials — keep biometric preference
                        getSharedPreferences("secure_prefs", MODE_PRIVATE)
                                .edit()
                                .remove("saved_email")
                                .remove("saved_password")
                                .apply();

                        // DON'T disable biometric_enabled here anymore

                        mAuth.signOut();
                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnBack.setOnClickListener(v -> finish());
    }
}