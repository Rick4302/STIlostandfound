package com.example.stilostandfound;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.auth.FirebaseAuth;

public class ItemDetailsActivity extends AppCompatActivity {

    private static final String TAG = "ItemDetailsActivity";
    private ImageView btnBack, ivItemPhoto;
    private TextView tvKeyId, tvItemName, tvDateFound, tvLocation, tvDescription;
    private AppCompatButton btnClaim;

    private String currentStatus;
    private String reportedBy;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_details);

        mAuth = FirebaseAuth.getInstance();

        bindViews();
        populateData();
        setupClickListeners();
    }

    private void bindViews() {
        btnBack       = findViewById(R.id.btnBack);
        ivItemPhoto   = findViewById(R.id.ivItemPhoto);
        tvKeyId       = findViewById(R.id.tvKeyId);
        tvItemName    = findViewById(R.id.tvItemName);
        tvDateFound   = findViewById(R.id.tvDateFound);
        tvLocation    = findViewById(R.id.tvLocation);
        tvDescription = findViewById(R.id.tvDescription);
        btnClaim      = findViewById(R.id.btnClaim);
    }

    private void populateData() {
        Intent intent = getIntent();
        String docId       = intent.getStringExtra("docId");
        String itemName    = intent.getStringExtra("itemName");
        String description = intent.getStringExtra("description");
        String dateTime    = intent.getStringExtra("dateTimeFound");
        String location    = intent.getStringExtra("location");
        String photoBase64 = intent.getStringExtra("photoBase64");
        String status      = intent.getStringExtra("status");
        reportedBy         = intent.getStringExtra("reportedBy");

        currentStatus = status;

        // Build Key-ID from docId
        String keyId = "STI-0000";
        if (docId != null && docId.length() >= 4) {
            keyId = "STI-" + docId.substring(0, Math.min(8, docId.length())).toUpperCase();
        }

        tvKeyId.setText("Key-ID: " + keyId);
        tvItemName.setText(itemName != null ? itemName : "");
        tvDateFound.setText(dateTime != null ? dateTime : "");
        tvLocation.setText(location != null ? location : "");
        tvDescription.setText(description != null ? description : "");

        loadBase64Image(photoBase64, ivItemPhoto);
        updateClaimButtonState(status, reportedBy);
    }

    private void updateClaimButtonState(String status, String reportedBy) {
        String currentUserId = mAuth.getCurrentUser() != null
                ? mAuth.getCurrentUser().getUid() : null;
        boolean isOwnItem = currentUserId != null && currentUserId.equals(reportedBy);

        if (isOwnItem) {
            btnClaim.setText("Your Item");
            btnClaim.setEnabled(false);
            btnClaim.setAlpha(0.6f);
            return;
        }

        if (status == null || status.isEmpty() ||
                "unclaimed".equalsIgnoreCase(status) ||
                "storage".equalsIgnoreCase(status) ||
                "rejected".equalsIgnoreCase(status)) {
            btnClaim.setText("Claim Item");
            btnClaim.setEnabled(true);
            btnClaim.setAlpha(1.0f);
            return;
        }

        switch (status.toLowerCase()) {
            case "pending":
                btnClaim.setText("Pending Admin Review");
                btnClaim.setEnabled(false);
                btnClaim.setAlpha(0.6f);
                break;
            case "approved":
            case "claimed":
                btnClaim.setText("Already Claimed");
                btnClaim.setEnabled(false);
                btnClaim.setAlpha(0.6f);
                break;
            default:
                btnClaim.setText("Claim Item");
                btnClaim.setEnabled(true);
                btnClaim.setAlpha(1.0f);
        }
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnClaim.setOnClickListener(v -> {
            String status   = getIntent().getStringExtra("status");
            String docId    = getIntent().getStringExtra("docId");
            String itemName = getIntent().getStringExtra("itemName");

            String currentUserId = mAuth.getCurrentUser() != null
                    ? mAuth.getCurrentUser().getUid() : null;
            boolean isOwnItem = currentUserId != null && currentUserId.equals(reportedBy);

            if (isOwnItem) {
                Toast.makeText(this, "You cannot claim your own item",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (status == null || status.isEmpty() ||
                    "unclaimed".equalsIgnoreCase(status) ||
                    "storage".equalsIgnoreCase(status) ||
                    "rejected".equalsIgnoreCase(status)) {
                Intent claimIntent = new Intent(this, ClaimItemActivity.class);
                claimIntent.putExtra("docId", docId);
                claimIntent.putExtra("itemName", itemName);
                claimIntent.putExtra("dateTimeFound", getIntent().getStringExtra("dateTimeFound")); // ← ADD
                startActivity(claimIntent);
            } else if ("pending".equalsIgnoreCase(status)) {
                Toast.makeText(this, "Item is pending admin review",
                        Toast.LENGTH_SHORT).show();
            } else if ("approved".equalsIgnoreCase(status) ||
                    "claimed".equalsIgnoreCase(status)) {
                Toast.makeText(this, "This item has already been claimed",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadBase64Image(String base64, ImageView imageView) {
        if (base64 == null || base64.isEmpty()) {
            imageView.setImageResource(R.drawable.ic_camera);
            return;
        }
        new Thread(() -> {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                imageView.post(() -> {
                    if (bitmap != null) imageView.setImageBitmap(bitmap);
                    else imageView.setImageResource(R.drawable.ic_camera);
                });
            } catch (Exception e) {
                imageView.post(() -> imageView.setImageResource(R.drawable.ic_camera));
            }
        }).start();
    }
}