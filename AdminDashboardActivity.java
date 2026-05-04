package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import android.widget.ImageButton;
import java.util.Date;

public class AdminDashboardActivity extends AppCompatActivity {

    private TextView tvWelcome, tvPendingClaimsCount, tvTotalFoundCount, tvRecoveredCount, tvThisMonthCount;
    private ImageButton btnAdminProfile;
    private LinearLayout cardPendingClaims, cardFoundItemList, cardRecoveredItemHistory;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_dashboard);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        tvWelcome = findViewById(R.id.tvWelcome);
        tvPendingClaimsCount = findViewById(R.id.tvPendingClaimsCount);
        tvTotalFoundCount = findViewById(R.id.tvTotalFoundCount);
        tvRecoveredCount = findViewById(R.id.tvRecoveredCount);
        tvThisMonthCount = findViewById(R.id.tvThisMonthCount);
        btnAdminProfile = findViewById(R.id.btnAdminProfile);
        cardPendingClaims = findViewById(R.id.cardPendingClaims);
        cardFoundItemList = findViewById(R.id.cardFoundItemList);
        cardRecoveredItemHistory = findViewById(R.id.cardRecoveredItemHistory);

        loadAdminProfile();
        loadStatistics();
        setupClickListeners();


    }

    private void loadAdminProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String name = document.getString("fullName");
                        if (name != null && !name.isEmpty()) {
                            tvWelcome.setText("Welcome, " + name + "!");
                        }
                    }
                })
                .addOnFailureListener(e -> {});
    }

    private void loadStatistics() {
        // Load Pending Claims
        db.collection("claims")
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    tvPendingClaimsCount.setText(String.valueOf(queryDocumentSnapshots.size()));
                });

        // Load Total Found Items
        db.collection("foundItems")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    tvTotalFoundCount.setText(String.valueOf(queryDocumentSnapshots.size()));
                });

        // Load Claimed/Recovered Items
        db.collection("foundItems")
                .whereEqualTo("status", "claimed")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    tvRecoveredCount.setText(String.valueOf(queryDocumentSnapshots.size()));
                });

        // Load This Month Items
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date firstDayOfMonth = cal.getTime();

        com.google.firebase.Timestamp startOfMonth = new com.google.firebase.Timestamp(firstDayOfMonth);

        // Load This Month Items - filter by dateTimeFound string parsing
        db.collection("foundItems")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int thisMonthCount = 0;
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
                            "MMMM dd, yyyy - hh:mm a", java.util.Locale.getDefault());

                    java.util.Calendar now = java.util.Calendar.getInstance();
                    int currentMonth = now.get(java.util.Calendar.MONTH);
                    int currentYear = now.get(java.util.Calendar.YEAR);

                    for (com.google.firebase.firestore.QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String dateTimeFound = doc.getString("dateTimeFound");
                        if (dateTimeFound != null) {
                            try {
                                java.util.Date date = sdf.parse(dateTimeFound);
                                if (date != null) {
                                    java.util.Calendar itemCal = java.util.Calendar.getInstance();
                                    itemCal.setTime(date);
                                    if (itemCal.get(java.util.Calendar.MONTH) == currentMonth &&
                                            itemCal.get(java.util.Calendar.YEAR) == currentYear) {
                                        thisMonthCount++;
                                    }
                                }
                            } catch (Exception e) {
                                Log.d("ADMIN_DEBUG", "Date parse error: " + dateTimeFound);
                            }
                        }
                    }
                    tvThisMonthCount.setText(String.valueOf(thisMonthCount));
                });
    }

    private void setupClickListeners() {
        // Pending Claims - Navigate to PendingClaimsActivity
        cardPendingClaims.setOnClickListener(v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, PendingClaimsActivity.class);
            startActivity(intent);
        });

        // Found Item List - Navigate to admin view (filter by status: storage, claimed, etc.)
        cardFoundItemList.setOnClickListener(v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, AdminFoundItemsActivity.class);
            startActivity(intent);
        });

        // Recovered Item History - Show items with status "claimed"
        cardRecoveredItemHistory.setOnClickListener(v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, RecoveredItemsHistoryActivity.class);
            startActivity(intent);
        });

        btnAdminProfile.setOnClickListener(v -> {
            startActivity(new Intent(AdminDashboardActivity.this, AdminProfileActivity.class));
        });

    }
}