package com.example.stilostandfound;

import com.google.firebase.Timestamp;

public class ClaimHistoryItem {
    private String claimId;
    private String itemName;
    private String keyId;
    private String fullName;
    private String status;
    private String rejectionReason;
    private String foundItemId;
    private Timestamp timestamp;

    public ClaimHistoryItem() {}

    public String getClaimId() { return claimId; }
    public void setClaimId(String claimId) { this.claimId = claimId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getKeyId() { return keyId; }
    public void setKeyId(String keyId) { this.keyId = keyId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public String getFoundItemId() { return foundItemId; }
    public void setFoundItemId(String foundItemId) { this.foundItemId = foundItemId; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }

    private String dateTimeFound;

    public String getDateTimeFound() { return dateTimeFound; }
    public void setDateTimeFound(String dateTimeFound) { this.dateTimeFound = dateTimeFound; }

    public String getFormattedDate() {
        if (timestamp == null) return "N/A";
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
                "MMM dd, yyyy - hh:mm a", java.util.Locale.getDefault());
        return sdf.format(timestamp.toDate());
    }
}