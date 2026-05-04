package com.example.stilostandfound;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ViewFlipper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class ClaimItemActivity extends AppCompatActivity {


    private android.widget.ImageView btnBack;
    private ViewFlipper viewFlipper;

    // Form fields
    private EditText etFullName, etAge, etGender, etCourse, etContact, etEmail;
    private AppCompatButton btnCancel, btnSubmitClaim;

    // Success screen
    private TextView tvSuccessKeyId, tvSuccessItemName;
    private AppCompatButton btnOkGotIt;

    // Item data
    private String docId, itemName, keyId, dateTimeFound;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_claim_item);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        // Get passed item info
        docId    = getIntent().getStringExtra("docId");
        itemName = getIntent().getStringExtra("itemName");
        dateTimeFound = getIntent().getStringExtra("dateTimeFound");
        keyId    = (docId != null && docId.length() >= 4)
                ? "STI-" + docId.substring(0, Math.min(8, docId.length())).toUpperCase()
                : "STI-0000";

        bindViews();
        prefillFromProfile(); // auto-fill if user is logged in
        setupClickListeners();
    }

    private void bindViews() {
        btnBack         = findViewById(R.id.btnBack);
        viewFlipper     = findViewById(R.id.viewFlipper);
        etFullName      = findViewById(R.id.etFullName);
        etAge           = findViewById(R.id.etAge);
        etGender        = findViewById(R.id.etGender);
        etCourse        = findViewById(R.id.etCourse);
        etContact       = findViewById(R.id.etContact);
        etEmail         = findViewById(R.id.etEmail);
        btnCancel       = findViewById(R.id.btnCancel);
        btnSubmitClaim  = findViewById(R.id.btnSubmitClaim);
        tvSuccessKeyId  = findViewById(R.id.tvSuccessKeyId);
        tvSuccessItemName = findViewById(R.id.tvSuccessItemName);
        btnOkGotIt      = findViewById(R.id.btnOkGotIt);
    }

    // Pre-fill name and email from Firestore user profile
    private void prefillFromProfile() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String name  = doc.getString("fullName");
                        String email = doc.getString("email");
                        String phone = doc.getString("contactNumber");
                        if (name  != null) etFullName.setText(name);
                        if (email != null) etEmail.setText(email);
                        if (phone != null) etContact.setText(phone);
                    }
                });
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());

        btnSubmitClaim.setOnClickListener(v -> validateAndSubmit());

        btnOkGotIt.setOnClickListener(v -> {
            // Go back to the list, clearing the stack
            Intent intent = new Intent(this, BrowseLostItemsActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }

    private void validateAndSubmit() {
        String fullName = etFullName.getText().toString().trim();
        String age      = etAge.getText().toString().trim();
        String gender   = etGender.getText().toString().trim();
        String course   = etCourse.getText().toString().trim();
        String contact  = etContact.getText().toString().trim();
        String email    = etEmail.getText().toString().trim();

        if (fullName.isEmpty()) { etFullName.setError("Required"); etFullName.requestFocus(); return; }
        if (age.isEmpty())      { etAge.setError("Required");      etAge.requestFocus();      return; }
        if (gender.isEmpty())   { etGender.setError("Required");   etGender.requestFocus();   return; }
        if (course.isEmpty())   { etCourse.setError("Required");   etCourse.requestFocus();   return; }
        if (contact.isEmpty())  { etContact.setError("Required");  etContact.requestFocus();  return; }
        if (email.isEmpty())    { etEmail.setError("Required");    etEmail.requestFocus();    return; }

        ProgressDialog progress = new ProgressDialog(this);
        progress.setMessage("Submitting claim…");
        progress.setCancelable(false);
        progress.show();

        String userId = mAuth.getCurrentUser() != null
                ? mAuth.getCurrentUser().getUid() : "guest";

        // Save claim to Firestore
        Map<String, Object> claim = new HashMap<>();
        claim.put("foundItemId", docId);
        claim.put("itemName",    itemName);
        claim.put("keyId",       keyId);
        claim.put("claimedBy",   userId);
        claim.put("fullName",    fullName);
        claim.put("age",         age);
        claim.put("gender",      gender);
        claim.put("course",      course);
        claim.put("contact",     contact);
        claim.put("email",       email);
        claim.put("status",      "pending");  // pending | approved | rejected
        claim.put("timestamp",   com.google.firebase.Timestamp.now());
        claim.put("dateTimeFound", dateTimeFound != null ? dateTimeFound : ""); // ← ADD

        db.collection("claims").add(claim)
                .addOnSuccessListener(docRef -> {
                    // Also update the found item status to "claimed"
                    db.collection("foundItems").document(docId)
                            .update("status", "claimed")
                            .addOnCompleteListener(task -> {
                                progress.dismiss();
                                showSuccessScreen();
                            });
                })
                .addOnFailureListener(e -> {
                    progress.dismiss();
                    Toast.makeText(this, "Failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void showSuccessScreen() {
        tvSuccessKeyId.setText("Key-ID: " + keyId);
        tvSuccessItemName.setText(itemName);
        viewFlipper.setDisplayedChild(1); // switch to success screen
    }
}