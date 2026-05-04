package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    // Add these fields
    private EditText etFullName, etStudentId, etEmail, etPassword, etConfirmPassword,
            etCourse, etSection, etContact;  // NEW
    private ImageButton ibTogglePassword, ibToggleConfirmPassword;
    private Button btnRegister;
    private TextView tvLoginRedirect;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        initViews();
        setupClickListeners();
    }

    private void initViews() {
        etFullName              = findViewById(R.id.etFullName);
        etStudentId             = findViewById(R.id.etStudentId);
        etEmail                 = findViewById(R.id.etEmail);
        etPassword              = findViewById(R.id.etPassword);
        etConfirmPassword       = findViewById(R.id.etConfirmPassword);
        ibTogglePassword        = findViewById(R.id.ibTogglePassword);
        ibToggleConfirmPassword = findViewById(R.id.ibToggleConfirmPassword);
        btnRegister             = findViewById(R.id.btnRegister);
        tvLoginRedirect         = findViewById(R.id.tvLoginRedirect);
        etCourse   = findViewById(R.id.etCourse);
        etSection  = findViewById(R.id.etSection);
        etContact  = findViewById(R.id.etContact);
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

        // Toggle confirm password visibility
        ibToggleConfirmPassword.setOnClickListener(v -> {
            isConfirmPasswordVisible = !isConfirmPasswordVisible;
            if (isConfirmPasswordVisible) {
                etConfirmPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                ibToggleConfirmPassword.setImageResource(R.drawable.ic_baseline_visibility_24);
            } else {
                etConfirmPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
                ibToggleConfirmPassword.setImageResource(R.drawable.ic_baseline_visibility_off_24);
            }
            etConfirmPassword.setSelection(etConfirmPassword.getText().length());
        });

        // Register button
        btnRegister.setOnClickListener(v -> {
            String fullName        = etFullName.getText().toString().trim();
            String studentId       = etStudentId.getText().toString().trim();
            String email           = etEmail.getText().toString().trim();
            String password        = etPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();
            String course   = etCourse.getText().toString().trim();
            String section  = etSection.getText().toString().trim();
            String contact  = etContact.getText().toString().trim();
            handleRegister(fullName, studentId, email, password, confirmPassword, course, section, contact);
        });

        // Back to Login
        tvLoginRedirect.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void handleRegister(String fullName, String studentId, String email,
                                String password, String confirmPassword,
                                String course, String section, String contact) {
        if (fullName.isEmpty()) {
            etFullName.setError("Full name is required");
            etFullName.requestFocus();
            return;
        }
        if (studentId.isEmpty()) {
            etStudentId.setError("Student ID is required");
            etStudentId.requestFocus();
            return;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }
        if (password.isEmpty() || password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return;
        }
        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return;
        }
        if (course.isEmpty()) {
            etCourse.setError("Course is required");
            etCourse.requestFocus();
            return;
        }
        if (section.isEmpty()) {
            etSection.setError("Section is required");
            etSection.requestFocus();
            return;
        }
        if (contact.isEmpty()) {
            etContact.setError("Contact number is required");
            etContact.requestFocus();
            return;
        }

        btnRegister.setEnabled(false);
        btnRegister.setText("Checking details...");

// Step 1: Check for duplicates FIRST
        checkForDuplicates(studentId, email, contact, () -> {

            // Step 2: No duplicates — create Firebase Auth account
            btnRegister.setText("Creating account...");
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(authResult -> {
                        FirebaseUser newUser = authResult.getUser();
                        if (newUser == null) {
                            btnRegister.setEnabled(true);
                            btnRegister.setText("Register");
                            ToastHelper.show(this, "Registration error. Please try again.",
                                    Toast.LENGTH_SHORT);
                            return;
                        }
                        // Step 3: Save to Firestore + send verification email
                        saveUserToFirestore(newUser, fullName, studentId, email, course, section, contact);
                    })
                    .addOnFailureListener(e -> {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Register");
                        ToastHelper.show(this, "Registration failed: " + e.getMessage(),
                                Toast.LENGTH_LONG);
                    });
        });
    }

    private void checkForDuplicates(String studentId, String email, String contact,
                                    Runnable onNoDuplicates) {

        // Check if studentId is already taken
        db.collection("users")
                .whereEqualTo("studentId", studentId)
                .get()
                .addOnSuccessListener(studentIdSnapshot -> {

                    if (!studentIdSnapshot.isEmpty()) {
                        // ❌ Student ID already registered
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Register");
                        etStudentId.setError("This Student ID is already registered");
                        etStudentId.requestFocus();
                        return;
                    }

                    // Check if email is already taken
                    db.collection("users")
                            .whereEqualTo("email", email)
                            .get()
                            .addOnSuccessListener(emailSnapshot -> {

                                if (!emailSnapshot.isEmpty()) {
                                    // ❌ Email already registered
                                    btnRegister.setEnabled(true);
                                    btnRegister.setText("Register");
                                    etEmail.setError("This email is already registered");
                                    etEmail.requestFocus();
                                    return;
                                }

                                // Check if contact number is already taken
                                db.collection("users")
                                        .whereEqualTo("contact", contact)
                                        .get()
                                        .addOnSuccessListener(contactSnapshot -> {

                                            if (!contactSnapshot.isEmpty()) {
                                                // ❌ Contact number already registered
                                                btnRegister.setEnabled(true);
                                                btnRegister.setText("Register");
                                                etContact.setError("This contact number is already registered");
                                                etContact.requestFocus();
                                                return;
                                            }

                                            // ✅ All clear — no duplicates found
                                            onNoDuplicates.run();
                                        })
                                        .addOnFailureListener(e -> {
                                            btnRegister.setEnabled(true);
                                            btnRegister.setText("Register");
                                            ToastHelper.show(this, "Error checking contact: " + e.getMessage(),
                                                    Toast.LENGTH_LONG);
                                        });
                            })
                            .addOnFailureListener(e -> {
                                btnRegister.setEnabled(true);
                                btnRegister.setText("Register");
                                ToastHelper.show(this, "Error checking email: " + e.getMessage(),
                                        Toast.LENGTH_LONG);
                            });
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    btnRegister.setText("Register");
                    ToastHelper.show(this, "Error checking student ID: " + e.getMessage(),
                            Toast.LENGTH_LONG);
                });
    }

    private void saveUserToFirestore(FirebaseUser newUser, String fullName, String studentId,
                                     String email, String course, String section, String contact) {
        Map<String, Object> user = new HashMap<>();
        user.put("fullName",   fullName);
        user.put("studentId",  studentId);
        user.put("email",      email);
        user.put("course",     course);
        user.put("section",    section);
        user.put("contact",    contact);
        user.put("role",       "student");
        user.put("createdAt",  com.google.firebase.Timestamp.now());

        db.collection("users").document(newUser.getUid()).set(user)
                .addOnSuccessListener(unused -> {
                    // ✅ Send verification email BEFORE redirecting
                    FirebaseUser firebaseUser = mAuth.getCurrentUser();
                    if (firebaseUser != null) {
                        firebaseUser.sendEmailVerification()
                                .addOnSuccessListener(aVoid -> {
                                    ToastHelper.show(this,
                                            "Account created! Please check your email to verify your account.",
                                            Toast.LENGTH_LONG);

                                    // ✅ Sign out so they must verify before logging in
                                    mAuth.signOut();

                                    // ✅ Go to Login, NOT Dashboard
                                    Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    // Still redirect to login even if email fails
                                    ToastHelper.show(this,
                                            "Account created but failed to send verification email: " + e.getMessage(),
                                            Toast.LENGTH_LONG);
                                    mAuth.signOut();
                                    Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    btnRegister.setText("Register");
                    ToastHelper.show(this, "Failed to save profile: " + e.getMessage(),
                            Toast.LENGTH_LONG);
                });
    }
}