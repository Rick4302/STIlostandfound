package com.example.stilostandfound;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.ProgressDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;


import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class ReportFoundItemActivity extends AppCompatActivity {

    // ── Views ──────────────────────────────────────────────────────────────
    private ImageView btnBack;
    private EditText etItemName, etDescription, etLocation;
    private TextView tvDateTime;
    private LinearLayout layoutDateTimePicker;

    private LinearLayout layoutCameraPlaceholder;
    private ImageView ivCapturedPhoto;
    private Button btnTakePhoto, btnRetakePhoto, btnSubmitReport;

    // ── State ──────────────────────────────────────────────────────────────
    private Uri photoUri;           // URI of the captured photo file
    private File photoFile;         // Temp file for the camera output
    private String selectedDateTime = ""; // Formatted date+time string

    // ── Firebase ───────────────────────────────────────────────────────────
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    // ── Camera launcher ────────────────────────────────────────────────────
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && photoUri != null) {
                    ivCapturedPhoto.setImageURI(photoUri);
                    ivCapturedPhoto.setVisibility(View.VISIBLE);
                    layoutCameraPlaceholder.setVisibility(View.GONE);
                    btnRetakePhoto.setVisibility(View.VISIBLE);
                    btnTakePhoto.setText("📷  Change Photo");
                } else {
                    Toast.makeText(this, "Photo capture cancelled.", Toast.LENGTH_SHORT).show();
                }
            });

    // ── Camera permission launcher ─────────────────────────────────────────
    private final ActivityResultLauncher<String> requestCameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    openCamera();
                } else {
                    Toast.makeText(this,
                            "Camera permission is required to take photos.",
                            Toast.LENGTH_SHORT).show();
                }
            });

    // ──────────────────────────────────────────────────────────────────────
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_found_item);

        // Firebase
        mAuth   = FirebaseAuth.getInstance();
        db      = FirebaseFirestore.getInstance();

        bindViews();
        setupClickListeners();
    }

    // ── View binding ───────────────────────────────────────────────────────
    private void bindViews() {
        btnBack                 = findViewById(R.id.btnBack);
        etItemName              = findViewById(R.id.etItemName);
        etDescription           = findViewById(R.id.etDescription);
        etLocation              = findViewById(R.id.etLocation);
        tvDateTime              = findViewById(R.id.tvDateTime);
        layoutDateTimePicker    = findViewById(R.id.layoutDateTimePicker);
        layoutCameraPlaceholder = findViewById(R.id.layoutCameraPlaceholder);
        ivCapturedPhoto         = findViewById(R.id.ivCapturedPhoto);
        btnTakePhoto            = findViewById(R.id.btnTakePhoto);
        btnRetakePhoto          = findViewById(R.id.btnRetakePhoto);
        btnSubmitReport         = findViewById(R.id.btnSubmitReport);
    }

    // ── Listeners ──────────────────────────────────────────────────────────
    private void setupClickListeners() {

        btnBack.setOnClickListener(v -> finish());

        // Date & Time picker
        layoutDateTimePicker.setOnClickListener(v -> showDateTimePicker());

        // Take photo
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndOpen());

        // Retake: just reopen camera
        btnRetakePhoto.setOnClickListener(v -> checkCameraPermissionAndOpen());

        // Submit
        btnSubmitReport.setOnClickListener(v -> validateAndSubmit());
    }

    // ── Date / Time picker ─────────────────────────────────────────────────
    private void showDateTimePicker() {
        final Calendar cal = Calendar.getInstance();

        DatePickerDialog datePicker = new DatePickerDialog(
                this,
                (view, year, month, day) -> {
                    // After date chosen, open time picker
                    TimePickerDialog timePicker = new TimePickerDialog(
                            this,
                            (tView, hour, minute) -> {
                                // Build display string
                                cal.set(year, month, day, hour, minute);
                                SimpleDateFormat sdf =
                                        new SimpleDateFormat("MMMM dd, yyyy - hh:mm a", Locale.getDefault());
                                selectedDateTime = sdf.format(cal.getTime());
                                tvDateTime.setText(selectedDateTime);
                                tvDateTime.setTextColor(
                                        ContextCompat.getColor(this, R.color.text_primary));
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            false
                    );
                    timePicker.show();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        datePicker.show();
    }

    // ── Camera ─────────────────────────────────────────────────────────────
    private void checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void openCamera() {
        try {
            photoFile = createImageFile();
            if (photoFile == null) {
                Toast.makeText(this, "Could not create image file.", Toast.LENGTH_SHORT).show();
                return;
            }
            photoUri = FileProvider.getUriForFile(
                    this,
                    getApplicationContext().getPackageName() + ".fileprovider",
                    photoFile
            );
            takePictureLauncher.launch(photoUri);
        } catch (IOException e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Creates a uniquely named temp image file in the app's Pictures directory.
     */
    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new Date());
        String imageFileName = "FOUND_ITEM_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (storageDir != null && !storageDir.exists()) {
            storageDir.mkdirs();
        }
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    // ── Submit ─────────────────────────────────────────────────────────────
    private void validateAndSubmit() {
        String itemName    = etItemName.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String location    = etLocation.getText().toString().trim();

        if (itemName.isEmpty()) {
            etItemName.setError("Item name is required.");
            etItemName.requestFocus();
            return;
        }
        if (description.isEmpty()) {
            etDescription.setError("Description is required.");
            etDescription.requestFocus();
            return;
        }
        if (selectedDateTime.isEmpty()) {
            Toast.makeText(this, "Please select date & time found.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (location.isEmpty()) {
            etLocation.setError("Location is required.");
            etLocation.requestFocus();
            return;
        }

        // Photo is optional but recommended — warn if missing
        if (photoUri == null) {
            Toast.makeText(this, "Tip: Adding a photo helps identify the item faster!",
                    Toast.LENGTH_SHORT).show();
        }

        ProgressDialog progress = new ProgressDialog(this);
        progress.setMessage("Submitting report…");
        progress.setCancelable(false);
        progress.show();

        if (photoUri != null) {
            uploadPhotoThenSave(itemName, description, location, progress);
        } else {
            saveToFirestore(itemName, description, location, null, progress);
        }
    }

    /**
     * Uploads the captured photo to Firebase Storage, then saves the report.
     */
    private void uploadPhotoThenSave(String itemName, String description,
                                     String location, ProgressDialog progress) {
        if (photoFile == null || !photoFile.exists() || photoFile.length() == 0) {
            progress.dismiss();
            Toast.makeText(this, "Photo file missing. Try retaking.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Compress the image first so it fits in Firestore (max 1MB per document)
            android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeFile(photoFile.getAbsolutePath());

            // Resize to max 800px wide to keep size small
            int maxWidth = 800;
            if (bitmap.getWidth() > maxWidth) {
                float ratio = (float) maxWidth / bitmap.getWidth();
                int newHeight = (int) (bitmap.getHeight() * ratio);
                bitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, maxWidth, newHeight, true);
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 60, baos);
            byte[] imageBytes = baos.toByteArray();

            // Check size — Firestore document limit is 1MB
            if (imageBytes.length > 900000) {
                progress.dismiss();
                Toast.makeText(this, "Photo is too large even after compression. Try retaking.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            String base64Image = android.util.Base64.encodeToString(imageBytes, android.util.Base64.DEFAULT);
            saveToFirestore(itemName, description, location, base64Image, progress);

        } catch (Exception e) {
            progress.dismiss();
            Toast.makeText(this, "Could not process photo: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    // Add this helper method too:
    private byte[] getBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int len;
        while ((len = inputStream.read(buffer)) != -1) {
            byteBuffer.write(buffer, 0, len);
        }
        return byteBuffer.toByteArray();
    }

    /**
     * Saves the report document to the "foundItems" Firestore collection.
     */
    private void saveToFirestore(String itemName, String description,
                                 String location, String photoData,
                                 ProgressDialog progress) {

        String userId = mAuth.getCurrentUser() != null
                ? mAuth.getCurrentUser().getUid()
                : "guest";

        Map<String, Object> report = new HashMap<>();
        report.put("itemName",    itemName);
        report.put("description", description);
        report.put("dateTimeFound", selectedDateTime);
        report.put("location",    location);
        report.put("photoBase64", photoData != null ? photoData : "");
        report.put("reportedBy",  userId);
        report.put("status", "storage");   // storage | pending | claimed
        report.put("timestamp",   com.google.firebase.Timestamp.now());

        db.collection("foundItems")
                .add(report)
                .addOnSuccessListener(docRef -> {
                    progress.dismiss();
                    Toast.makeText(this,
                            "Report submitted successfully!", Toast.LENGTH_SHORT).show();
                    finish(); // Go back to Dashboard
                })
                .addOnFailureListener(e -> {
                    progress.dismiss();
                    Toast.makeText(this,
                            "Failed to submit: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}