package com.example.stilostandfound;

import com.google.firebase.Timestamp;

public class Claim {
    private String claimId;
    private String foundItemId;
    private String itemName;
    private String keyId;
    private String claimedBy;
    private String fullName;
    private String status;  // pending, approved, rejected
    private String rejectionReason;
    private Timestamp timestamp;

    // Default constructor for Firestore
    public Claim() {}

    public Claim(String claimId, String foundItemId, String itemName, String keyId,
                 String claimedBy, String fullName, String status, String rejectionReason, Timestamp timestamp) {
        this.claimId = claimId;
        this.foundItemId = foundItemId;
        this.itemName = itemName;
        this.keyId = keyId;
        this.claimedBy = claimedBy;
        this.fullName = fullName;
        this.status = status;
        this.rejectionReason = rejectionReason;
        this.timestamp = timestamp;
    }

    // Getters
    public String getClaimId() { return claimId; }
    public String getFoundItemId() { return foundItemId; }
    public String getItemName() { return itemName; }
    public String getKeyId() { return keyId; }
    public String getClaimedBy() { return claimedBy; }
    public String getFullName() { return fullName; }
    public String getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public Timestamp getTimestamp() { return timestamp; }

    // Setters
    public void setClaimId(String claimId) { this.claimId = claimId; }
    public void setFoundItemId(String foundItemId) { this.foundItemId = foundItemId; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public void setKeyId(String keyId) { this.keyId = keyId; }
    public void setClaimedBy(String claimedBy) { this.claimedBy = claimedBy; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setStatus(String status) { this.status = status; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }

    public String getFormattedDate() {
        if (timestamp == null) return "";
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MMM dd, yyyy - hh:mm a", java.util.Locale.getDefault());
        return sdf.format(timestamp.toDate());
    }
}