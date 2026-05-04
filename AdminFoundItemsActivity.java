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

public class AdminFoundItemsActivity extends AppCompatActivity {

    private ImageView btnBack;
    private RecyclerView rvFoundItems;
    private Button btnStorageFilter, btnPendingFilter;
    private FoundItemAdapter adapter;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_found_items);

        db = FirebaseFirestore.getInstance();
        bindViews();
        setupRecyclerView();
        setupClickListeners();
        loadFoundItems("storage");
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btnBack);
        rvFoundItems = findViewById(R.id.rvFoundItems);
        btnStorageFilter = findViewById(R.id.btnStorageFilter);
        btnPendingFilter = findViewById(R.id.btnPendingFilter);
    }

    private void setupRecyclerView() {
        adapter = new FoundItemAdapter(item -> {});
        rvFoundItems.setLayoutManager(new LinearLayoutManager(this));
        rvFoundItems.setAdapter(adapter);
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnStorageFilter.setOnClickListener(v -> {
            loadFoundItems("storage");
            updateFilterButtons(true);
        });

        btnPendingFilter.setOnClickListener(v -> {
            loadFoundItems("pending");
            updateFilterButtons(false);
        });
    }

    private void loadFoundItems(String status) {
        db.collection("foundItems")
                .whereEqualTo("status", status)
                .get()
                .addOnSuccessListener(snapshots -> {
                    Log.d("FOUND_DEBUG", "Query status: " + status + " | Results: " + snapshots.size());
                    List<FoundItem> tempList = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        FoundItem item = doc.toObject(FoundItem.class);
                        item.setDocId(doc.getId());
                        tempList.add(item);
                    }
                    adapter.setItems(tempList);
                    updateTabCounts();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void updateTabCounts() {
        db.collection("foundItems").whereEqualTo("status", "storage").get()
                .addOnSuccessListener(s ->
                        btnStorageFilter.setText("Storage (" + s.size() + ")")
                );
        db.collection("foundItems").whereEqualTo("status", "pending").get()
                .addOnSuccessListener(s ->
                        btnPendingFilter.setText("Pending (" + s.size() + ")")
                );
    }

    private void updateFilterButtons(boolean isStorage) {
        if (isStorage) {
            btnStorageFilter.setBackgroundResource(R.drawable.bg_button_tab_active);
            btnStorageFilter.setTextColor(getResources().getColor(R.color.white));
            btnPendingFilter.setBackgroundResource(R.drawable.bg_button_tab_inactive);
            btnPendingFilter.setTextColor(getResources().getColor(R.color.text_primary));
        } else {
            btnStorageFilter.setBackgroundResource(R.drawable.bg_button_tab_inactive);
            btnStorageFilter.setTextColor(getResources().getColor(R.color.text_primary));
            btnPendingFilter.setBackgroundResource(R.drawable.bg_button_tab_active);
            btnPendingFilter.setTextColor(getResources().getColor(R.color.white));
        }
    }
}