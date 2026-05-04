package com.example.stilostandfound;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class PendingClaimsActivity extends AppCompatActivity {

    private ImageView btnBack;
    private RecyclerView rvClaims;
    private Button btnPendingFilter, btnApprovedFilter;
    private ClaimsAdapter adapter;
    private List<Claim> claims;
    private FirebaseFirestore db;
    private String currentFilter = "pending";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pending_claims);

        db = FirebaseFirestore.getInstance();

        bindViews();
        setupRecyclerView();
        setupClickListeners();
        loadClaims("pending");
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btnBack);
        rvClaims = findViewById(R.id.rvClaims);
        btnPendingFilter = findViewById(R.id.btnPendingFilter);
        btnApprovedFilter = findViewById(R.id.btnApprovedFilter);
    }

    private void setupRecyclerView() {
        claims = new ArrayList<>();
        // Pass true for isAdminView to show action buttons
        adapter = new ClaimsAdapter(this, claim -> {}, true);
        rvClaims.setLayoutManager(new LinearLayoutManager(this));
        rvClaims.setAdapter(adapter);
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnPendingFilter.setOnClickListener(v -> {
            currentFilter = "pending";
            loadClaims("pending");
            updateFilterButtons(true);
        });

        btnApprovedFilter.setOnClickListener(v -> {
            currentFilter = "approved";
            loadClaims("approved");
            updateFilterButtons(false);
        });
    }

    private void loadClaims(String status) {
        db.collection("claims")
                .whereEqualTo("status", status)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    claims.clear();

                    // Debug: Log the count
                    int count = queryDocumentSnapshots.size();
                    Toast.makeText(this, "Found " + count + " " + status + " claims", Toast.LENGTH_SHORT).show();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            Claim claim = document.toObject(Claim.class);
                            if (claim.getClaimId() == null || claim.getClaimId().isEmpty()) {
                                claim.setClaimId(document.getId());
                            }
                            Log.d("CLAIMS_DEBUG", "claimId: " + claim.getClaimId() +
                                    " | foundItemId: " + claim.getFoundItemId());
                            claims.add(claim);
                        } catch (Exception e) {
                            Toast.makeText(PendingClaimsActivity.this, "Error parsing claim: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }

                    adapter.setItems(claims);

                    // Update button counts
                    updateTabCounts();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading claims: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    e.printStackTrace();
                });
    }

    private void updateTabCounts() {
        // Count pending claims
        db.collection("claims")
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(pendingSnapshots -> {
                    int pendingCount = pendingSnapshots.size();
                    btnPendingFilter.setText("Pending (" + pendingCount + ")");
                });

        // Count approved claims
        db.collection("claims")
                .whereEqualTo("status", "approved")
                .get()
                .addOnSuccessListener(approvedSnapshots -> {
                    int approvedCount = approvedSnapshots.size();
                    btnApprovedFilter.setText("Approved (" + approvedCount + ")");
                });
    }

    private void updateFilterButtons(boolean isPending) {
        if (isPending) {
            btnPendingFilter.setBackgroundResource(R.drawable.bg_button_tab_active);
            btnPendingFilter.setTextColor(getResources().getColor(R.color.white));
            btnApprovedFilter.setBackgroundResource(R.drawable.bg_button_tab_inactive);
            btnApprovedFilter.setTextColor(getResources().getColor(R.color.text_primary));
        } else {
            btnPendingFilter.setBackgroundResource(R.drawable.bg_button_tab_inactive);
            btnPendingFilter.setTextColor(getResources().getColor(R.color.text_primary));
            btnApprovedFilter.setBackgroundResource(R.drawable.bg_button_tab_active);
            btnApprovedFilter.setTextColor(getResources().getColor(R.color.white));
        }
    }
}