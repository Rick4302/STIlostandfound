package com.example.stilostandfound;


import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.biometric.BiometricManager;

public class SettingsActivity extends AppCompatActivity {

    private SwitchCompat switchBiometric, switchTwoFactorAuth, switchDarkMode;
    private TextView tvBiometricStatus;
    private LinearLayout btnChangePassword, btnTermsOfService, btnPrivacyPolicy, btnFAQ;
    private TextView tvProfileVisibility, tvAppVersion;
    private boolean isInitializing = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);

        initViews();
        setupClickListeners();  // Set up listeners FIRST
        loadSettings();         // Load settings SECOND
        isInitializing = false; // Mark as done LAST
    }

    private void initViews() {
        switchBiometric    = findViewById(R.id.switchBiometric);
        tvBiometricStatus  = findViewById(R.id.tvBiometricStatus);
        switchTwoFactorAuth = findViewById(R.id.switchTwoFactorAuth);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnTermsOfService = findViewById(R.id.btnTermsOfService);
        btnPrivacyPolicy = findViewById(R.id.btnPrivacyPolicy);
        btnFAQ = findViewById(R.id.btnFAQ);
        tvProfileVisibility = findViewById(R.id.tvProfileVisibility);
        tvAppVersion = findViewById(R.id.tvAppVersion);

    }

    private void loadSettings() {
        // Load saved preferences from SharedPreferences
        boolean biometricEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                .getBoolean("biometric_enabled", false);

        BiometricManager biometricManager = BiometricManager.from(this);
        if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                == BiometricManager.BIOMETRIC_SUCCESS) {
            switchBiometric.setChecked(biometricEnabled);
            switchBiometric.setEnabled(true);
            tvBiometricStatus.setText("Use fingerprint to log in faster");
        } else {
            switchBiometric.setChecked(false);
            switchBiometric.setEnabled(false);
            tvBiometricStatus.setText("Fingerprint not available on this device");
        }

        boolean twoFactorEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                .getBoolean("two_factor_enabled", false);
        boolean darkModeEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                .getBoolean("dark_mode_enabled", false);


        switchTwoFactorAuth.setChecked(twoFactorEnabled);
        switchDarkMode.setChecked(darkModeEnabled);

        // Set app version
        tvAppVersion.setText("1.0.0");
    }


    private void setupClickListeners() {
        // Notifications Toggle
        switchBiometric.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isInitializing) return;

            BiometricManager biometricManager = BiometricManager.from(this);
            if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    != BiometricManager.BIOMETRIC_SUCCESS) {
                switchBiometric.setChecked(false);
                ToastHelper.show(this, "Fingerprint not available on this device",
                        Toast.LENGTH_SHORT);
                return;
            }

            getSharedPreferences("settings", MODE_PRIVATE)
                    .edit()
                    .putBoolean("biometric_enabled", isChecked)
                    .apply();

            ToastHelper.show(this,
                    isChecked ? "Fingerprint login enabled" : "Fingerprint login disabled",
                    Toast.LENGTH_SHORT);
        });

        // Two-Factor Authentication Toggle
        switchTwoFactorAuth.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                showTwoFactorDialog();
            } else {
                getSharedPreferences("settings", MODE_PRIVATE)
                        .edit()
                        .putBoolean("two_factor_enabled", false)
                        .apply();
                ToastHelper.show(this, "Two-Factor Authentication disabled", Toast.LENGTH_SHORT);
            }
        });

        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isInitializing) return;

            ThemeHelper.setDarkMode(this, isChecked);

            ToastHelper.show(SettingsActivity.this,
                    isChecked ? "Dark mode enabled" : "Dark mode disabled",
                    Toast.LENGTH_SHORT);
        });
        // Profile Visibility
        tvProfileVisibility.setOnClickListener(v -> showProfileVisibilityDialog());

        // Change Password
        btnChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(SettingsActivity.this, ChangePasswordActivity.class);
            startActivity(intent);
        });

        // Terms of Service
        btnTermsOfService.setOnClickListener(v -> {
            showSimpleDialog("Terms of Service",
                    "Terms of Service\n\n" +

                            "By using this app, you agree to use it only for its intended purpose, which is reporting and claiming lost and found items.\n\n" +

                            "Users must provide accurate information and must not submit false, misleading, or inappropriate content.\n\n" +

                            "You are responsible for maintaining the confidentiality of your account credentials and all activities under your account.\n\n" +

                            "Administrators reserve the right to review, approve, or reject item claims and remove any content that violates these terms.\n\n" +

                            "Any misuse of the app, including fraudulent claims or inappropriate behavior, may result in account suspension.\n\n" +

                            "This application is developed for academic purposes and is not an official system of STI College.\n\n" +

                            "By continuing to use the app, you agree to these terms."
            );
        });

        // Privacy Policy
        btnPrivacyPolicy.setOnClickListener(v -> {
            showSimpleDialog("Privacy Policy",
                    "Privacy Policy\n\n" +

                            "This app collects basic user information such as name and email to allow account creation and login. " +
                            "Users may also submit lost or found item details, including descriptions and images.\n\n" +

                            "All data is stored securely using Firebase services, including Authentication, Firestore, and Storage.\n\n" +

                            "Your information is used only for app functionality, such as reporting, viewing, and claiming items. " +
                            "We do not sell or share your personal data with third parties.\n\n" +

                            "Users are responsible for keeping their login credentials secure and for the content they upload.\n\n" +

                            "This application is developed for academic purposes and is not an official system of STI College.\n\n" +

                            "For concerns, please contact the developers."
            );
        });

        // FAQ
        btnFAQ.setOnClickListener(v -> {
            showSimpleDialog("Frequently Asked Questions",
                    "Q: How do I report a lost item?\n\n" +
                            "A: Go to Dashboard > Report Found Item and fill in the details.\n\n" +
                            "Q: How do I claim an item?\n\n" +
                            "A: Browse items and click on the item you want to claim.");
        });
    }

    private void showTwoFactorDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Enable Two-Factor Authentication")
                .setMessage("Two-Factor Authentication will add an extra layer of security to your account. " +
                        "You will receive a code via email each time you log in.")
                .setPositiveButton("Enable", (dialog, which) -> {
                    getSharedPreferences("settings", MODE_PRIVATE)
                            .edit()
                            .putBoolean("two_factor_enabled", true)
                            .apply();
                    ToastHelper.show(this, "Two-Factor Authentication enabled", Toast.LENGTH_SHORT);
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    switchTwoFactorAuth.setChecked(false);
                    dialog.dismiss();
                })
                .show();
    }

    private void showProfileVisibilityDialog() {
        String[] options = {"Public - Everyone can see", "Private - Only me"};
        int currentSelection = 0; // Default to Public

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Profile Visibility")
                .setSingleChoiceItems(options, currentSelection, null)
                .setPositiveButton("Save", (dialog, which) -> {
                    int selected = ((AlertDialog) dialog).getListView().getCheckedItemPosition();
                    String visibility = selected == 0 ? "Public" : "Private";
                    tvProfileVisibility.setText(visibility);
                    getSharedPreferences("settings", MODE_PRIVATE)
                            .edit()
                            .putString("profile_visibility", visibility)
                            .apply();
                    ToastHelper.show(this, "Profile visibility set to " + visibility, Toast.LENGTH_SHORT);
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showSimpleDialog(String title, String message) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(title)
                .setMessage(message)
                .setPositiveButton("Close", (dialog, which) -> dialog.dismiss())
                .show();
    }
}