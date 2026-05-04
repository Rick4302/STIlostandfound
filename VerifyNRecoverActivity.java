package com.example.stilostandfound;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.firestore.FirebaseFirestore;

public class VerifyNRecoverActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvKeyId, tvItemName, tvClaimerName, tvClaimerAge, tvClaimerSection, tvClaimerCourse, tvClaimerContact;
    private CheckBox cbPhysicalId, cbSignedLogbook, cbMasterKey;
    private Button btnFinalizeRecovery, btnRejectClaim;
    private FirebaseFirestore db;

    private String claimId, itemName, keyId, claimerName, claimerUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_verify_nrecover);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        ThemeHelper.applyTheme(this);
        db = FirebaseFirestore.getInstance();

        bindViews();
        getIntentData();
        setupClickListeners();
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btnBack);
        tvKeyId = findViewById(R.id.tvKeyId);
        tvItemName = findViewById(R.id.tvItemName);
        tvClaimerName = findViewById(R.id.tvClaimerName);
        tvClaimerAge = findViewById(R.id.tvClaimerAge);
        tvClaimerSection = findViewById(R.id.tvClaimerSection);
        tvClaimerCourse = findViewById(R.id.tvClaimerCourse);
        tvClaimerContact = findViewById(R.id.tvClaimerContact);
        cbPhysicalId = findViewById(R.id.cbPhysicalId);
        cbSignedLogbook = findViewById(R.id.cbSignedLogbook);
        cbMasterKey = findViewById(R.id.cbMasterKey);
        btnFinalizeRecovery = findViewById(R.id.btnFinalizeRecovery);
        btnRejectClaim = findViewById(R.id.btnRejectClaim);  // NEW
    }

    private void getIntentData() {
        claimId = getIntent().getStringExtra("claimId");
        itemName = getIntent().getStringExtra("itemName");
        keyId = getIntent().getStringExtra("keyId");
        claimerName = getIntent().getStringExtra("fullName");
        claimerUid = getIntent().getStringExtra("claimerEmail");

        tvKeyId.setText(keyId);
        tvItemName.setText(itemName);
        tvClaimerName.setText(claimerName);

        if (claimerUid != null) {
            loadClaimerInfo(claimerUid);
        }
    }

    private void loadClaimerInfo(String uid) {
        db.collection("users").document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String age     = doc.getString("age");       // still N/A, not collected
                        String section = doc.getString("section");
                        String course  = doc.getString("course");
                        String contact = doc.getString("contact");

                        tvClaimerAge.setText(age != null ? age : "N/A");
                        tvClaimerSection.setText(section != null ? section : "N/A");
                        tvClaimerCourse.setText(course != null ? course : "N/A");
                        tvClaimerContact.setText(contact != null ? contact : "N/A");
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load claimer info", Toast.LENGTH_SHORT).show()
                );
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnFinalizeRecovery.setOnClickListener(v -> {
            if (!cbPhysicalId.isChecked() || !cbSignedLogbook.isChecked() || !cbMasterKey.isChecked()) {
                Toast.makeText(this, "Please complete all verification checks before finalizing recovery.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            showConfirmationDialog();
        });

        // NEW: Reject button listener
        btnRejectClaim.setOnClickListener(v -> showRejectionDialog());
    }

    private void showConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Recovery")
                .setMessage("Are you sure you want to finalize the recovery of this item?\n\nItem: " + itemName +
                        "\nClaimer: " + claimerName)
                .setPositiveButton("Yes, Finalize", (dialog, which) -> finalizeRecovery())
                .setNegativeButton("Cancel", null)
                .show();
    }

    // NEW: Show dialog with a text field for rejection reason
    private void showRejectionDialog() {
        // Inflate a simple input layout
        EditText etReason = new EditText(this);
        etReason.setHint("Enter reason for rejection");
        etReason.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etReason.setMinLines(2);
        etReason.setPadding(48, 24, 48, 24);

        new AlertDialog.Builder(this)
                .setTitle("Reject Claim")
                .setMessage("Please provide a reason for rejecting this claim.\n\nItem: " + itemName +
                        "\nClaimer: " + claimerName)
                .setView(etReason)
                .setPositiveButton("Reject", (dialog, which) -> {
                    String reason = etReason.getText().toString().trim();
                    if (reason.isEmpty()) {
                        Toast.makeText(this, "Please enter a rejection reason.", Toast.LENGTH_SHORT).show();
                        // Re-open the dialog so they don't lose context
                        showRejectionDialog();
                        return;
                    }
                    rejectClaim(reason);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // NEW: Write rejection to Firestore
    private void rejectClaim(String reason) {
        db.collection("claims").document(claimId)
                .update(
                        "status", "rejected",
                        "rejectionReason", reason
                )
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Claim rejected.", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error rejecting claim: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void finalizeRecovery() {
        db.collection("claims").document(claimId)
                .update("status", "approved")
                .addOnSuccessListener(aVoid -> {
                    String foundItemId = getIntent().getStringExtra("foundItemId");
                    if (foundItemId != null) {
                        db.collection("foundItems").document(foundItemId)
                                .update("status", "claimed")
                                .addOnSuccessListener(v -> {
                                    Toast.makeText(VerifyNRecoverActivity.this,
                                            "Recovery finalized successfully!", Toast.LENGTH_SHORT).show();
                                    finish();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(VerifyNRecoverActivity.this,
                                                "Error updating item status", Toast.LENGTH_SHORT).show()
                                );
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error finalizing recovery: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }
}