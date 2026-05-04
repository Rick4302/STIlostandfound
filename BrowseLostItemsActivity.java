package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class BrowseLostItemsActivity extends AppCompatActivity {

    private ImageView btnBack;
    private EditText etSearch;
    private RecyclerView recyclerFoundItems;
    private LinearLayout layoutEmpty;
    private LinearLayout bottomNavHome, bottomNavFound, bottomNavClaims, bottomNavProfile;

    private FoundItemAdapter adapter;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_browse_lost_items);

        db = FirebaseFirestore.getInstance();

        bindViews();
        setupRecyclerView();
        setupSearch();
        setupClickListeners();
        loadFoundItems();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the list when returning to this activity
        loadFoundItems();
    }

    private void bindViews() {
        btnBack             = findViewById(R.id.btnBack);
        etSearch            = findViewById(R.id.etSearch);
        recyclerFoundItems  = findViewById(R.id.recyclerFoundItems);
        layoutEmpty         = findViewById(R.id.layoutEmpty);
        bottomNavHome       = findViewById(R.id.bottomNavHome);
        bottomNavFound      = findViewById(R.id.bottomNavFound);
        bottomNavClaims     = findViewById(R.id.bottomNavClaims);
        bottomNavProfile    = findViewById(R.id.bottomNavProfile);
    }

    private void setupRecyclerView() {
        adapter = new FoundItemAdapter(item -> {
            // On item click → open ItemDetailsActivity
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
        recyclerFoundItems.setLayoutManager(new LinearLayoutManager(this));
        recyclerFoundItems.setAdapter(adapter);
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
                layoutEmpty.setVisibility(adapter.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerFoundItems.setVisibility(adapter.isEmpty() ? View.GONE : View.VISIBLE);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());

        bottomNavHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });

        bottomNavFound.setOnClickListener(v ->
                startActivity(new Intent(this, MyFoundItemsActivity.class)));

        bottomNavClaims.setOnClickListener(v ->
                startActivity(new Intent(this, MyClaimsActivity.class)));

        bottomNavProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void loadFoundItems() {
        db.collection("foundItems")
                .whereIn("status", java.util.Arrays.asList("storage", "pending"))
                .get()  // Removed orderBy - will sort in code
                .addOnSuccessListener(querySnapshot -> {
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

                    // Sort by timestamp in code (newest first)
                    items.sort((a, b) -> {
                        try {
                            Object timeA = a.getDateTimeFound();
                            Object timeB = b.getDateTimeFound();
                            if (timeA instanceof com.google.firebase.Timestamp && timeB instanceof com.google.firebase.Timestamp) {
                                return ((com.google.firebase.Timestamp) timeB).compareTo((com.google.firebase.Timestamp) timeA);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                        return 0;
                    });

                    adapter.setItems(items);
                    layoutEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                    recyclerFoundItems.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load items: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }
}