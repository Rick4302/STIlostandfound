package com.example.stilostandfound;

// Model class for a found item from Firestore
public class FoundItem {
    private String docId;
    private String itemName;
    private String description;
    private String dateTimeFound;
    private String location;
    private String photoBase64;
    private String status;
    private String reportedBy;
    private boolean hasRejectedClaim;

    public FoundItem() {} // required for Firestore

    public FoundItem(String docId, String itemName, String description,
                     String dateTimeFound, String location,
                     String photoBase64, String status, String reportedBy) {
        this.docId         = docId;
        this.itemName      = itemName;
        this.description   = description;
        this.dateTimeFound = dateTimeFound;
        this.location      = location;
        this.photoBase64   = photoBase64;
        this.status        = status;
        this.reportedBy    = reportedBy;
    }

    // Generate a display Key-ID from the Firestore document ID (first 8 chars)
    public String getKeyId() {
        if (docId == null || docId.length() < 4) return "STI-0000";
        return "STI-" + docId.substring(0, Math.min(8, docId.length())).toUpperCase();
    }

    public String getDocId()         { return docId; }
    public String getItemName()      { return itemName; }
    public String getDescription()   { return description; }
    public String getDateTimeFound() { return dateTimeFound; }
    public String getLocation()      { return location; }
    public String getPhotoBase64()   { return photoBase64; }
    public String getStatus()        { return status; }
    public String getReportedBy()    { return reportedBy; }

    public void setDocId(String docId)                 { this.docId = docId; }
    public void setItemName(String itemName)            { this.itemName = itemName; }
    public void setDescription(String description)      { this.description = description; }
    public void setDateTimeFound(String dateTimeFound)  { this.dateTimeFound = dateTimeFound; }
    public void setLocation(String location)            { this.location = location; }
    public void setPhotoBase64(String photoBase64)      { this.photoBase64 = photoBase64; }
    public void setStatus(String status)                { this.status = status; }
    public void setReportedBy(String reportedBy)        { this.reportedBy = reportedBy; }
    public boolean isHasRejectedClaim() { return hasRejectedClaim; }
    public void setHasRejectedClaim(boolean hasRejectedClaim) { this.hasRejectedClaim = hasRejectedClaim; }
}