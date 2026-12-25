package com.cyberseva.model;

import java.time.LocalDateTime;

public class Acknowledgement {
    private long id;
    private long requestId;
    private String requestNumber;
    private String serviceName;
    private long cafeId;
    private String cafeName;
    private String referenceNumber;
    private String storedFilename;
    private String originalFilenameSanitized;
    private String contentType;
    private long fileSizeBytes;
    private String sha256Checksum;
    private String storageRelativePath;
    private String remarks;
    private long uploadedByUserId;
    private LocalDateTime uploadedAt;
    private boolean deleted;
    private LocalDateTime deletedAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getRequestId() { return requestId; }
    public void setRequestId(long requestId) { this.requestId = requestId; }

    public String getRequestNumber() { return requestNumber; }
    public void setRequestNumber(String requestNumber) { this.requestNumber = requestNumber; }

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public long getCafeId() { return cafeId; }
    public void setCafeId(long cafeId) { this.cafeId = cafeId; }

    public String getCafeName() { return cafeName; }
    public void setCafeName(String cafeName) { this.cafeName = cafeName; }

    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

    public String getStoredFilename() { return storedFilename; }
    public void setStoredFilename(String storedFilename) { this.storedFilename = storedFilename; }

    public String getOriginalFilenameSanitized() { return originalFilenameSanitized; }
    public void setOriginalFilenameSanitized(String originalFilenameSanitized) { this.originalFilenameSanitized = originalFilenameSanitized; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public String getSha256Checksum() { return sha256Checksum; }
    public void setSha256Checksum(String sha256Checksum) { this.sha256Checksum = sha256Checksum; }

    public String getStorageRelativePath() { return storageRelativePath; }
    public void setStorageRelativePath(String storageRelativePath) { this.storageRelativePath = storageRelativePath; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public long getUploadedByUserId() { return uploadedByUserId; }
    public void setUploadedByUserId(long uploadedByUserId) { this.uploadedByUserId = uploadedByUserId; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }

    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
