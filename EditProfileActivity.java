package com.example.stilostandfound;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class EditProfileActivity extends AppCompatActivity {

    private EditText etEditFullName, etEditStudentId, etEditEmail, etEditContact;
    private AppCompatButton btnSave, btnCancel;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etEditFullName = findViewById(R.id.etEditFullName);
        etEditStudentId = findViewById(R.id.etEditStudentId);
        etEditEmail = findViewById(R.id.etEditEmail);
        etEditContact = findViewById(R.id.etEditContact);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            userId = user.getUid();
            loadUserData();
        }

        setupClickListeners();
    }

    private void loadUserData() {
        db.collection("users").document(userId).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        etEditFullName.setText(document.getString("fullName"));
                        etEditStudentId.setText(document.getString("studentId"));
                        etEditEmail.setText(document.getString("email"));
                        etEditContact.setText(document.getString("contact") != null ?
                                document.getString("contact") : "");
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error loading profile: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    private void setupClickListeners() {
        btnSave.setOnClickListener(v -> saveChanges());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void saveChanges() {
        String fullName = etEditFullName.getText().toString().trim();
        String contact = etEditContact.getText().toString().trim();

        if (fullName.isEmpty()) {
            etEditFullName.setError("Full name is required");
            return;
        }

        btnSave.setEnabled(false);
        btnSave.setText("Saving...");

        db.collection("users").document(userId)
                .update(
                        "fullName", fullName,
                        "contact", contact
                )
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnSave.setEnabled(true);
                    btnSave.setText("Save Changes");
                    Toast.makeText(this, "Error saving changes: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }
}