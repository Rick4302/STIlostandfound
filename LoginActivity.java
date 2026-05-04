package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private ImageButton ibTogglePassword;
    private Button btnLogin, btnBrowseGuest;
    private TextView tvForgotPassword, tvErrorMessage, tvRegister;
    private TextView tvVerificationWarning;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private boolean isPasswordVisible = false;
    private LinearLayout layoutBiometric;
    private android.widget.ImageButton btnBiometric;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        initViews();
        setupClickListeners();
    }


    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            if (currentUser.isEmailVerified()) {
                checkBiometricLogin(); // Only call this, it handles redirect internally
            } else {
                mAuth.signOut();
            }
        }
    }

    private void initViews() {
        etEmail          = findViewById(R.id.etEmail);
        etPassword       = findViewById(R.id.etPassword);
        ibTogglePassword = findViewById(R.id.ibTogglePassword);
        btnLogin         = findViewById(R.id.btnLogin);
        btnBrowseGuest   = findViewById(R.id.btnBrowseGuest);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        tvErrorMessage   = findViewById(R.id.tvErrorMessage);
        tvRegister       = findViewById(R.id.tvRegister);
        tvVerificationWarning = findViewById(R.id.tvVerificationWarning);
        layoutBiometric = findViewById(R.id.layoutBiometric);
        btnBiometric = findViewById(R.id.btnBiometric);

        boolean biometricEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                .getBoolean("biometric_enabled", false);

// Check if saved credentials exist
        String savedEmail = getSharedPreferences("secure_prefs", MODE_PRIVATE)
                .getString("saved_email", null);

        androidx.biometric.BiometricManager bm = androidx.biometric.BiometricManager.from(this);
        boolean canUseBiometric = bm.canAuthenticate(
                androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
                == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS;

        layoutBiometric.setVisibility(
                (biometricEnabled && canUseBiometric) ? View.VISIBLE : View.GONE
        );
    }

    private void setupClickListeners() {

        // Toggle password visibility
        ibTogglePassword.setOnClickListener(v -> {
            isPasswordVisible = !isPasswordVisible;
            if (isPasswordVisible) {
                etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                ibTogglePassword.setImageResource(R.drawable.ic_baseline_visibility_24);
            } else {
                etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
                ibTogglePassword.setImageResource(R.drawable.ic_baseline_visibility_off_24);
            }
            etPassword.setSelection(etPassword.getText().length());
        });

        // Login button
        btnLogin.setOnClickListener(v -> {
            String email    = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            handleLogin(email, password);
        });

        // Browse as Guest
        btnBrowseGuest.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
            intent.putExtra("isGuest", true);
            startActivity(intent);
        });

        // Forgot password
        tvForgotPassword.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.setError("Enter your email above first");
                etEmail.requestFocus();
                return;
            }
            mAuth.sendPasswordResetEmail(email)
                    .addOnSuccessListener(unused ->
                            ToastHelper.show(this, "Password reset email sent to " + email, Toast.LENGTH_LONG))
                    .addOnFailureListener(e ->
                            ToastHelper.show(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG));
        });

        // Go to Register
        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));

        btnBiometric.setOnClickListener(v -> checkBiometricLogin());
    }

    private void handleLogin(String email, String password) {
        if (email.isEmpty()) {
            etEmail.setError("Email address is required");
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return;
        }
        if (!isNetworkAvailable()) {
            tvErrorMessage.setVisibility(View.VISIBLE);
            tvErrorMessage.setText("No internet connection. Please check your network.");
            return;
        }

        tvErrorMessage.setVisibility(View.GONE);
        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    // Save credentials if biometric is enabled
                    boolean biometricEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                            .getBoolean("biometric_enabled", false);
                    if (biometricEnabled) {
                        getSharedPreferences("secure_prefs", MODE_PRIVATE)
                                .edit()
                                .putString("saved_email", email)
                                .putString("saved_password", password)
                                .apply();
                    }
                    String uid = authResult.getUser().getUid();
                    checkRoleAndRedirect(uid);
                });
    }

    private void checkRoleAndRedirect(String uid) {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser != null && !firebaseUser.isEmailVerified()) {
            mAuth.signOut();
            btnLogin.setEnabled(true);
            btnLogin.setText("Log In");
            tvErrorMessage.setVisibility(View.GONE);
            tvVerificationWarning.setVisibility(View.VISIBLE);

            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Email Not Verified")
                    .setMessage("Your email has not been verified yet. Would you like us to resend the verification email?")
                    .setPositiveButton("Resend", (dialog, which) -> {
                        String email    = etEmail.getText().toString().trim();
                        String password = etPassword.getText().toString().trim();
                        mAuth.signInWithEmailAndPassword(email, password)
                                .addOnSuccessListener(result -> {
                                    FirebaseUser user = mAuth.getCurrentUser();
                                    if (user != null) {
                                        user.sendEmailVerification()
                                                .addOnSuccessListener(v ->
                                                        ToastHelper.show(this,
                                                                "Verification email resent to " + email,
                                                                Toast.LENGTH_LONG))
                                                .addOnFailureListener(e ->
                                                        ToastHelper.show(this,
                                                                "Failed to resend: " + e.getMessage(),
                                                                Toast.LENGTH_SHORT));
                                        mAuth.signOut();
                                    }
                                });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }

        db.collection("users").document(uid).get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        mAuth.signOut();
                        btnLogin.setEnabled(true);
                        btnLogin.setText("Log In");
                        tvErrorMessage.setVisibility(View.VISIBLE);
                        tvErrorMessage.setText("Account not found. Please register first.");
                        return;
                    }

                    String role = document.getString("role");
                    if (role == null) {
                        mAuth.signOut();
                        btnLogin.setEnabled(true);
                        btnLogin.setText("Log In");
                        tvErrorMessage.setVisibility(View.VISIBLE);
                        tvErrorMessage.setText("Account role not found. Please contact admin.");
                        return;
                    }

                    String userEmail = document.getString("email");

                    boolean twoFactorEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                            .getBoolean("two_factor_enabled", false);

                    if (twoFactorEnabled) {
                        String otp = OTPManager.generateOTP();

                        OTPManager.saveOTPToFirestore(uid, otp, new OTPManager.OTPCallback() {
                            @Override
                            public void onSuccess() {
                                OTPManager.sendOTPEmail(userEmail, otp, new OTPManager.OTPCallback() {
                                    @Override
                                    public void onSuccess() {
                                        Intent intent = new Intent(LoginActivity.this,
                                                OTPVerificationActivity.class);
                                        intent.putExtra("uid", uid);
                                        intent.putExtra("email", userEmail);
                                        intent.putExtra("role", role);
                                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                                Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                        startActivity(intent);
                                        finish();
                                    }

                                    @Override
                                    public void onFailure(String error) {
                                        ToastHelper.show(LoginActivity.this,
                                                "Failed to send OTP: " + error,
                                                Toast.LENGTH_LONG);
                                        btnLogin.setEnabled(true);
                                        btnLogin.setText("Log In");
                                    }
                                });
                            }

                            @Override
                            public void onFailure(String error) {
                                ToastHelper.show(LoginActivity.this,
                                        "Error: " + error, Toast.LENGTH_SHORT);
                            }
                        });

                    } else {
                        // No 2FA — go straight to dashboard
                        if ("admin".equals(role)) {
                            goToActivity(AdminDashboardActivity.class);
                        } else {
                            goToActivity(DashboardActivity.class);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("Log In");
                    ToastHelper.show(this, "Error: " + e.getMessage(),
                            Toast.LENGTH_LONG);
                });
    }

    private void goToActivity(Class<?> activityClass) {
        Intent intent = new Intent(LoginActivity.this, activityClass);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    private void checkBiometricLogin() {
        boolean biometricEnabled = getSharedPreferences("settings", MODE_PRIVATE)
                .getBoolean("biometric_enabled", false);

        FirebaseUser user = mAuth.getCurrentUser();

        // Not logged in and biometric off — do nothing, show login form
        if (!biometricEnabled) {
            if (user != null) checkRoleAndRedirect(user.getUid());
            return;
        }

        // Get saved credentials
        String savedEmail = getSharedPreferences("secure_prefs", MODE_PRIVATE)
                .getString("saved_email", null);
        String savedPassword = getSharedPreferences("secure_prefs", MODE_PRIVATE)
                .getString("saved_password", null);

        // No saved credentials yet — user needs to log in with password first
        if (savedEmail == null || savedPassword == null) {
            if (user != null) checkRoleAndRedirect(user.getUid());
            return;
        }

        // Show fingerprint prompt
        androidx.biometric.BiometricPrompt biometricPrompt = new androidx.biometric.BiometricPrompt(
                this,
                new androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            androidx.biometric.BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        mAuth.signInWithEmailAndPassword(savedEmail, savedPassword)
                                .addOnSuccessListener(authResult ->
                                        checkRoleAndRedirect(authResult.getUser().getUid())
                                )
                                .addOnFailureListener(e ->
                                        ToastHelper.show(LoginActivity.this,
                                                "Auto-login failed. Please use password.",
                                                Toast.LENGTH_SHORT)
                                );
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        ToastHelper.show(LoginActivity.this,
                                "Fingerprint not recognized. Try again.",
                                Toast.LENGTH_SHORT);
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        // User tapped "Use Password" — do nothing
                    }
                }
        );

        androidx.biometric.BiometricPrompt.PromptInfo promptInfo =
                new androidx.biometric.BiometricPrompt.PromptInfo.Builder()
                        .setTitle("STI Lost & Found")
                        .setSubtitle("Log in with your fingerprint")
                        .setNegativeButtonText("Use Password")
                        .build();

        biometricPrompt.authenticate(promptInfo);
    }
    private boolean isNetworkAvailable() {
        android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                getSystemService(CONNECTIVITY_SERVICE);
        android.net.NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }
}