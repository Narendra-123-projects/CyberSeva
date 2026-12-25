package com.cyberseva.model;

import java.time.LocalDateTime;

public class UploadedDocument {
    private long id;
    private long requestId;
    private Long requiredDocumentId;
    private String requiredDocumentName;
    private long uploadedByUserId;
    private String storedFilename;
    private String originalFilenameSanitized;
    private String contentType;
    private long fileSizeBytes;
    private String sha256Checksum;
    private String storageRelativePath;
    private LocalDateTime accessExpiresAt;
    private boolean deleted;
    private LocalDateTime deletedAt;
    private LocalDateTime uploadedAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getRequestId() { return requestId; }
    public void setRequestId(long requestId) { this.requestId = requestId; }

    public Long getRequiredDocumentId() { return requiredDocumentId; }
    public void setRequiredDocumentId(Long requiredDocumentId) { this.requiredDocumentId = requiredDocumentId; }

    public String getRequiredDocumentName() { return requiredDocumentName; }
    public void setRequiredDocumentName(String requiredDocumentName) { this.requiredDocumentName = requiredDocumentName; }

    public long getUploadedByUserId() { return uploadedByUserId; }
    public void setUploadedByUserId(long uploadedByUserId) { this.uploadedByUserId = uploadedByUserId; }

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

    public LocalDateTime getAccessExpiresAt() { return accessExpiresAt; }
    public void setAccessExpiresAt(LocalDateTime accessExpiresAt) { this.accessExpiresAt = accessExpiresAt; }

    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }

    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public boolean isExpired() {
        return accessExpiresAt != null && LocalDateTime.now().isAfter(accessExpiresAt);
    }
}
