package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class DashboardActivity extends AppCompatActivity {

    private TextView tvWelcome, tvSubtitle;
    private Button btnReportFound, btnBrowseLost;
    private LinearLayout bottomNavHome, bottomNavFound, bottomNavClaims, bottomNavProfile;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        tvWelcome   = findViewById(R.id.tvWelcome);
        tvSubtitle  = findViewById(R.id.tvSubtitle);
        btnReportFound = findViewById(R.id.btnReportFound);
        btnBrowseLost  = findViewById(R.id.btnBrowseLost);

        bottomNavHome   = findViewById(R.id.bottomNavHome);
        bottomNavFound  = findViewById(R.id.bottomNavFound);
        bottomNavClaims = findViewById(R.id.bottomNavClaims);
        bottomNavProfile = findViewById(R.id.bottomNavProfile);

        boolean isGuest = getIntent().getBooleanExtra("isGuest", false);

        if (!isGuest) {
            loadUserProfile();
        }

        setupClickListeners();
    }

    private void loadUserProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String name = document.getString("fullName");
                        tvWelcome.setText("Welcome!");
                        tvSubtitle.setText("Report found items or search\nfor lost items.");
                    }
                })
                .addOnFailureListener(e -> {
                    tvWelcome.setText("Welcome!");
                    tvSubtitle.setText("Report found items or search\nfor lost items.");
                });
    }

    private void setupClickListeners() {

        btnReportFound.setOnClickListener(v -> {
            // TODO: Navigate to ReportFoundItemActivity
            Intent intent = new Intent(DashboardActivity.this, ReportFoundItemActivity.class);
            startActivity(intent);
        });

        btnBrowseLost.setOnClickListener(v -> {
            // TODO: Navigate to BrowseLostItemsActivity
            Intent intent = new Intent(DashboardActivity.this, BrowseLostItemsActivity.class);
            startActivity(intent);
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