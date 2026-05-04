package com.example.stilostandfound;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class RecoveredItemsHistoryActivity extends AppCompatActivity {

    private ImageView btnBack;
    private RecyclerView rvRecoveredItems;
    private LinearLayout layoutEmpty;
    private TextView tvTotalCount;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_recovered_items_history);

        db = FirebaseFirestore.getInstance();

        btnBack = findViewById(R.id.btnBack);
        rvRecoveredItems = findViewById(R.id.rvRecoveredItems);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        tvTotalCount = findViewById(R.id.tvTotalCount);

        btnBack.setOnClickListener(v -> finish());
        rvRecoveredItems.setLayoutManager(new LinearLayoutManager(this));
        loadRecoveredItems();
    }

    private void loadRecoveredItems() {
        db.collection("claims")
                .whereIn("status", java.util.Arrays.asList("approved", "rejected"))
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<ClaimHistoryItem> items = new ArrayList<>();
                    int total = snapshots.size();

                    if (total == 0) {
                        tvTotalCount.setText("0");
                        layoutEmpty.setVisibility(View.VISIBLE);
                        rvRecoveredItems.setVisibility(View.GONE);
                        return;
                    }

                    final int[] completed = {0};

                    for (QueryDocumentSnapshot doc : snapshots) {
                        ClaimHistoryItem item = new ClaimHistoryItem();
                        item.setClaimId(doc.getId());
                        item.setItemName(doc.getString("itemName"));
                        item.setKeyId(doc.getString("keyId"));
                        item.setFullName(doc.getString("fullName"));
                        item.setStatus(doc.getString("status"));
                        item.setRejectionReason(doc.getString("rejectionReason"));
                        item.setFoundItemId(doc.getString("foundItemId"));
                        item.setTimestamp(doc.getTimestamp("timestamp"));

                        // Fetch dateTimeFound from foundItems
                        String foundItemId = doc.getString("foundItemId");
                        if (foundItemId != null) {
                            db.collection("foundItems").document(foundItemId)
                                    .get()
                                    .addOnSuccessListener(foundDoc -> {
                                        if (foundDoc.exists()) {
                                            item.setDateTimeFound(
                                                    foundDoc.getString("dateTimeFound"));
                                        }
                                        items.add(item);
                                        completed[0]++;
                                        if (completed[0] == total) updateUI(items);
                                    })
                                    .addOnFailureListener(e -> {
                                        items.add(item);
                                        completed[0]++;
                                        if (completed[0] == total) updateUI(items);
                                    });
                        } else {
                            items.add(item);
                            completed[0]++;
                            if (completed[0] == total) updateUI(items);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void updateUI(List<ClaimHistoryItem> items) {
        tvTotalCount.setText(String.valueOf(items.size()));
        if (items.isEmpty()) {
            layoutEmpty.setVisibility(View.VISIBLE);
            rvRecoveredItems.setVisibility(View.GONE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            rvRecoveredItems.setVisibility(View.VISIBLE);
            rvRecoveredItems.setAdapter(new VerdictHistoryAdapter(items));
        }
    }

    static class VerdictHistoryAdapter extends RecyclerView.Adapter<VerdictHistoryAdapter.VH> {

        private final List<ClaimHistoryItem> items;

        VerdictHistoryAdapter(List<ClaimHistoryItem> items) {
            this.items = items;
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_verdict_history, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            ClaimHistoryItem item = items.get(position);

            h.tvKeyId.setText(item.getKeyId() != null ? item.getKeyId() : "N/A");
            h.tvItemName.setText(item.getItemName() != null ? item.getItemName() : "N/A");
            h.tvClaimerName.setText("Claimer: " + (item.getFullName() != null ? item.getFullName() : "N/A"));
            String dateFound = item.getDateTimeFound();
            // FIXED — shows claim timestamp as fallback with a clear label
            if (dateFound != null && !dateFound.isEmpty()) {
                h.tvDate.setText("Found: " + dateFound);
            } else {
                // foundItem was deleted, fall back to claim timestamp
                h.tvDate.setText("Claimed: " + item.getFormattedDate());
            }

            if ("approved".equalsIgnoreCase(item.getStatus())) {
                h.tvVerdict.setText("✓ RECOVERED");
                h.tvVerdict.setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"));
                h.tvVerdict.setTextColor(android.graphics.Color.parseColor("#2E7D32"));
                h.tvRejectionReason.setVisibility(View.GONE);
            } else if ("rejected".equalsIgnoreCase(item.getStatus())) {
                h.tvVerdict.setText("✗ REJECTED");
                h.tvVerdict.setBackgroundColor(android.graphics.Color.parseColor("#FFEBEE"));
                h.tvVerdict.setTextColor(android.graphics.Color.parseColor("#C62828"));
                if (item.getRejectionReason() != null && !item.getRejectionReason().isEmpty()) {
                    h.tvRejectionReason.setText("Reason: " + item.getRejectionReason());
                    h.tvRejectionReason.setVisibility(View.VISIBLE);
                } else {
                    h.tvRejectionReason.setVisibility(View.GONE);
                }
            }
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvKeyId, tvItemName, tvClaimerName, tvDate, tvVerdict, tvRejectionReason;

            VH(View v) {
                super(v);
                tvKeyId           = v.findViewById(R.id.tvKeyId);
                tvItemName        = v.findViewById(R.id.tvItemName);
                tvClaimerName     = v.findViewById(R.id.tvClaimerName);
                tvDate            = v.findViewById(R.id.tvDate);
                tvVerdict         = v.findViewById(R.id.tvVerdict);
                tvRejectionReason = v.findViewById(R.id.tvRejectionReason);
            }
        }
    }
}