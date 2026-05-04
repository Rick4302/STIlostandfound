package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MyClaimsActivity extends AppCompatActivity {

    private ImageView btnBack;
    private RecyclerView recyclerActiveClaims, recyclerPastClaims;
    private LinearLayout layoutEmptyActive, layoutEmptyPast;
    private LinearLayout bottomNavHome, bottomNavFound, bottomNavClaims, bottomNavProfile;

    private ClaimsAdapter adapterActive, adapterPast;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_claims);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent intent = new Intent(MyClaimsActivity.this, DashboardActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });

        // Redirect to login if not authenticated
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please log in to view your claims.", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        bindViews();
        setupRecyclerViews();
        setupClickListeners();
        loadClaims();
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btnBack);
        recyclerActiveClaims = findViewById(R.id.recyclerActiveClaims);
        recyclerPastClaims = findViewById(R.id.recyclerPastClaims);
        layoutEmptyActive = findViewById(R.id.layoutEmptyActive);
        layoutEmptyPast = findViewById(R.id.layoutEmptyPast);
        bottomNavHome = findViewById(R.id.bottomNavHome);
        bottomNavFound = findViewById(R.id.bottomNavFound);
        bottomNavClaims = findViewById(R.id.bottomNavClaims);
        bottomNavProfile = findViewById(R.id.bottomNavProfile);
    }

    private void setupRecyclerViews() {
        // Active claims adapter
        adapterActive = new ClaimsAdapter(claim -> {
            // On claim click - could open details or action menu
            Toast.makeText(this, "Claim: " + claim.getItemName(), Toast.LENGTH_SHORT).show();
        });
        recyclerActiveClaims.setLayoutManager(new LinearLayoutManager(this));
        recyclerActiveClaims.setAdapter(adapterActive);

        // Past claims adapter
        adapterPast = new ClaimsAdapter(claim -> {
            // On claim click
            Toast.makeText(this, "Past Claim: " + claim.getItemName(), Toast.LENGTH_SHORT).show();
        });
        recyclerPastClaims.setLayoutManager(new LinearLayoutManager(this));
        recyclerPastClaims.setAdapter(adapterPast);
    }

    private void setupClickListeners() {

        btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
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



    private void loadClaims() {
        String uid = mAuth.getCurrentUser().getUid();

        db.collection("claims")
                .whereEqualTo("claimedBy", uid)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Claim> activeClaims = new ArrayList<>();
                    List<Claim> pastClaims = new ArrayList<>();

                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        Claim claim = new Claim(
                                doc.getId(),
                                doc.getString("foundItemId"),
                                doc.getString("itemName"),
                                doc.getString("keyId"),
                                doc.getString("claimedBy"),
                                doc.getString("fullName"),
                                doc.getString("status"),
                                doc.getString("rejectionReason"),
                                doc.getTimestamp("timestamp")
                        );

                        // Separate into active and past
                        String status = claim.getStatus();
                        if ("pending".equalsIgnoreCase(status)) {
                            activeClaims.add(claim);
                        } else if ("approved".equalsIgnoreCase(status) || "rejected".equalsIgnoreCase(status)) {
                            pastClaims.add(claim);
                        }
                    }

                    // Set active claims
                    adapterActive.setItems(activeClaims);
                    layoutEmptyActive.setVisibility(activeClaims.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
                    recyclerActiveClaims.setVisibility(activeClaims.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);

                    // Set past claims
                    adapterPast.setItems(pastClaims);
                    layoutEmptyPast.setVisibility(pastClaims.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
                    recyclerPastClaims.setVisibility(pastClaims.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load claims: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mAuth.getCurrentUser() != null) {
            loadClaims();
        }
    }
}
