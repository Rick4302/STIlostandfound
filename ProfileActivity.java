package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {

    private TextView tvProfileName, tvProfileStudentId, tvDetailStudentId, tvDetailEmail, tvDetailContact;
    private AppCompatButton btnEditProfile, btnSettings, btnLogOut;
    private LinearLayout bottomNavHome, bottomNavFound, bottomNavClaims, bottomNavProfile;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        loadUserProfile();
        setupClickListeners();
    }

    private void initViews() {
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileStudentId = findViewById(R.id.tvProfileStudentId);
        tvDetailStudentId = findViewById(R.id.tvDetailStudentId);
        tvDetailEmail = findViewById(R.id.tvDetailEmail);
        tvDetailContact = findViewById(R.id.tvDetailContact);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnSettings = findViewById(R.id.btnSettings);
        btnLogOut = findViewById(R.id.btnLogOut);

        bottomNavHome = findViewById(R.id.bottomNavHome);
        bottomNavFound = findViewById(R.id.bottomNavFound);
        bottomNavClaims = findViewById(R.id.bottomNavClaims);
        bottomNavProfile = findViewById(R.id.bottomNavProfile);
    }

    private void loadUserProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String fullName = document.getString("fullName");
                        String studentId = document.getString("studentId");
                        String email = document.getString("email");
                        String contact = document.getString("contact");

                        tvProfileName.setText(fullName != null ? fullName : "Student");
                        tvProfileStudentId.setText(studentId != null ? studentId : "N/A");
                        tvDetailStudentId.setText(studentId != null ? studentId : "N/A");
                        tvDetailEmail.setText(email != null ? email : "N/A");
                        tvDetailContact.setText(contact != null ? contact : "Not added");
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ProfileActivity.this, "Error loading profile: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void setupClickListeners() {
        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
            startActivity(intent);
        });

        btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, SettingsActivity.class);
            startActivity(intent);
        });

        btnLogOut.setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        // Bottom Navigation
        bottomNavHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();  // ← Add this
        });

        bottomNavFound.setOnClickListener(v -> {
            Intent intent = new Intent(this, MyFoundItemsActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();  // ← Add this
        });

        bottomNavClaims.setOnClickListener(v -> {
            Intent intent = new Intent(this, MyClaimsActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();  // ← Add this
        });

        bottomNavProfile.setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();  // ← Add this
        });
    }
}