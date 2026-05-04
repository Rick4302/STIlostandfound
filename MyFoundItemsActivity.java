package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MyFoundItemsActivity extends AppCompatActivity {

    private ImageView btnBack;
    private EditText etSearch;
    private RecyclerView recyclerMyFoundItems;
    private LinearLayout layoutEmpty;
    private AppCompatButton btnReportNow;
    private LinearLayout bottomNavHome, bottomNavFound, bottomNavClaims, bottomNavProfile;

    private FoundItemAdapter adapter;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_found_items);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();



        // Redirect to login if not authenticated
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please log in to view your reports.", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        bindViews();
        setupRecyclerView();
        setupSearch();
        setupClickListeners();
        loadMyFoundItems();
    }

    private void bindViews() {
        btnBack              = findViewById(R.id.btnBack);
        etSearch             = findViewById(R.id.etSearch);
        recyclerMyFoundItems = findViewById(R.id.recyclerMyFoundItems);
        layoutEmpty          = findViewById(R.id.layoutEmpty);
        btnReportNow         = findViewById(R.id.btnReportNow);
        bottomNavHome        = findViewById(R.id.bottomNavHome);
        bottomNavFound       = findViewById(R.id.bottomNavFound);
        bottomNavClaims      = findViewById(R.id.bottomNavClaims);
        bottomNavProfile     = findViewById(R.id.bottomNavProfile);
    }

    private void setupRecyclerView() {
        adapter = new FoundItemAdapter(item -> {
            // Tap a card → view its details
            Intent intent = new Intent(this, ItemDetailsActivity.class);
            intent.putExtra("docId",         item.getDocId());
            intent.putExtra("itemName",      item.getItemName());
            intent.putExtra("description",   item.getDescription());
            intent.putExtra("dateTimeFound", item.getDateTimeFound());
            intent.putExtra("location",      item.getLocation());
            intent.putExtra("photoBase64",   item.getPhotoBase64());
            intent.putExtra("status",        item.getStatus());
            intent.putExtra("reportedBy",   item.getReportedBy());  // ← Add this
            startActivity(intent);
        });
        recyclerMyFoundItems.setLayoutManager(new LinearLayoutManager(this));
        recyclerMyFoundItems.setAdapter(adapter);
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
                updateEmptyState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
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

    private void loadMyFoundItems() {
        if (mAuth.getCurrentUser() == null) {
            Log.d("MY_FOUND_DEBUG", "User is NULL - not logged in");
            return;
        }
        String uid = mAuth.getCurrentUser().getUid();
        Log.d("MY_FOUND_DEBUG", "Current UID: " + uid);

        db.collection("foundItems")
                .whereEqualTo("reportedBy", uid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    Log.d("MY_FOUND_DEBUG", "Total docs returned: " + querySnapshot.size());
                    List<FoundItem> items = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        FoundItem item = new FoundItem(
                                doc.getId(),
                                doc.getString("itemName"),
                                doc.getString("description"),
                                doc.getString("dateTimeFound"),
                                doc.getString("location"),
                                doc.getString("photoBase64"),
                                doc.getString("status"),
                                doc.getString("reportedBy")
                        );
                        items.add(item);
                    }
                    adapter.setItems(items);
                    updateEmptyState();
                })
                .addOnFailureListener(e -> {
                    Log.d("MY_FOUND_DEBUG", "FAILED: " + e.getMessage());
                    Toast.makeText(this, "Failed to load: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void updateEmptyState() {
        boolean empty = adapter.isEmpty();
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerMyFoundItems.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // Refresh list when coming back from ReportFoundItemActivity
    @Override
    protected void onResume() {
        super.onResume();
        if (mAuth.getCurrentUser() != null) {
            loadMyFoundItems();
        }
    }
}