package com.cyberseva.service;

import com.cyberseva.dao.ServiceRequestDao;
import com.cyberseva.dao.ServiceRequiredDocumentDao;
import com.cyberseva.dao.UploadedDocumentDao;
import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.exception.ResourceNotFoundException;
import com.cyberseva.exception.SecurityViolationException;
import com.cyberseva.exception.UnauthorizedException;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.Role;
import com.cyberseva.model.ServiceRequest;
import com.cyberseva.model.ServiceRequiredDocument;
import com.cyberseva.model.UploadedDocument;
import com.cyberseva.util.AppConfig;
import com.cyberseva.util.DatabaseConnection;
import com.cyberseva.util.FileUploadUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Handles secure document upload (supplemental), authorized download (IDOR & expiration enforced),
 * and metadata retrieval.
 */
public class DocumentService {
    private final UploadedDocumentDao docDao = new UploadedDocumentDao();
    private final ServiceRequestDao requestDao = new ServiceRequestDao();
    private final ServiceRequiredDocumentDao reqDocDao = new ServiceRequiredDocumentDao();
    private final ActivityLogService logService = new ActivityLogService();

    public record DownloadBundle(UploadedDocument metadata, Path safeFilePath) {
    }

    public List<UploadedDocument> listForRequest(long requestId, Role role, Long customerId, Long cafeId) {
        try {
            ServiceRequest req = requestDao.findById(requestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
            ServiceRequestService.assertRequestAccess(req, role, customerId, cafeId);
            return docDao.findByRequestId(requestId);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load documents.", 500, ex);
        }
    }

    public long uploadAdditionalDocument(long requestId, Role role, long userId, String userEmail,
                                         Long customerId, Long requiredDocId,
                                         String originalFilename, String contentType, InputStream stream,
                                         String ip, String userAgent) {
        if (role != Role.CUSTOMER || customerId == null) {
            throw new UnauthorizedException("Only the owning customer can upload documents for a request.");
        }
        Path uploadRoot = AppConfig.getUploadBaseDir();
        String relPath = null;
        try {
            ServiceRequest req = requestDao.findById(requestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
            ServiceRequestService.assertRequestAccess(req, role, customerId, null);
            if (req.getStatus() == RequestStatus.COMPLETED || req.getStatus() == RequestStatus.REJECTED) {
                throw new SecurityViolationException("Documents cannot be uploaded to a closed request.");
            }

            Set<String> allowedTypes = Set.of("PDF", "JPG", "PNG");
            long maxBytes = AppConfig.getMaxFileSizeBytes();
            if (requiredDocId != null) {
                ServiceRequiredDocument reqDoc = reqDocDao.findById(requiredDocId)
                        .orElseThrow(() -> new ResourceNotFoundException("Document requirement not found."));
                if (reqDoc.getServiceId() != req.getServiceId()) {
                    throw new SecurityViolationException("Document requirement does not belong to this request's service.");
                }
                allowedTypes = Arrays.stream(reqDoc.getAllowedTypes().split(","))
                        .map(s -> s.trim().toUpperCase(Locale.ROOT))
                        .collect(Collectors.toSet());
                maxBytes = Math.min(reqDoc.getMaxSizeKb() * 1024L, maxBytes);
            }

            FileUploadUtil.StoredFile stored = FileUploadUtil.storeSecurely(
                    uploadRoot, originalFilename, contentType, stream, maxBytes, allowedTypes);
            relPath = stored.relativeStoragePath();

            UploadedDocument meta = new UploadedDocument();
            meta.setRequestId(requestId);
            meta.setRequiredDocumentId(requiredDocId);
            meta.setUploadedByUserId(userId);
            meta.setStoredFilename(stored.storedFilename());
            meta.setOriginalFilenameSanitized(stored.sanitizedOriginalName());
            meta.setContentType(stored.contentType());
            meta.setFileSizeBytes(stored.fileSizeBytes());
            meta.setSha256Checksum(stored.sha256Checksum());
            meta.setStorageRelativePath(stored.relativeStoragePath());
            meta.setAccessExpiresAt(LocalDateTime.now().plusDays(AppConfig.getDocumentAccessDays()));

            try (Connection conn = DatabaseConnection.getConnection()) {
                long docId = docDao.insert(conn, meta);
                logService.log(conn, userId, userEmail, "DOCUMENT_UPLOADED", "UPLOADED_DOCUMENT", docId,
                        ip, userAgent, "requestId=" + requestId + ", size=" + stored.fileSizeBytes());
                return docId;
            }
        } catch (CyberSevaException ex) {
            if (relPath != null) {
                FileUploadUtil.deleteSafely(uploadRoot, relPath);
            }
            throw ex;
        } catch (IOException | SQLException ex) {
            if (relPath != null) {
                FileUploadUtil.deleteSafely(uploadRoot, relPath);
            }
            throw new CyberSevaException("Failed to upload document.", 500, ex);
        }
    }

    /**
     * Authorizes ownership/assignment, verifies retention & expiry, validates canonical path,
     * and logs every download for auditability.
     */
    public DownloadBundle authorizeAndLocate(long documentId, Role role, long userId, String userEmail,
                                             Long customerId, Long cafeId, String ip, String userAgent) {
        try {
            UploadedDocument doc = docDao.findById(documentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
            ServiceRequest req = requestDao.findById(doc.getRequestId())
                    .orElseThrow(() -> new ResourceNotFoundException("Associated service request not found."));

            // Strict IDOR check
            ServiceRequestService.assertRequestAccess(req, role, customerId, cafeId);

            if (doc.isDeleted()) {
                throw new ResourceNotFoundException("This document has been deleted according to the retention policy.");
            }
            if (doc.isExpired()) {
                throw new CyberSevaException("Access to this document has expired under the retention policy.", 410);
            }

            Path safePath = FileUploadUtil.resolveSafePath(AppConfig.getUploadBaseDir(), doc.getStorageRelativePath());
            if (!Files.isRegularFile(safePath)) {
                throw new ResourceNotFoundException("Stored document file could not be located.");
            }

            logService.log(userId, userEmail, "DOCUMENT_DOWNLOADED", "UPLOADED_DOCUMENT", documentId,
                    ip, userAgent, "requestId=" + req.getId());
            return new DownloadBundle(doc, safePath);
        } catch (CyberSevaException ex) {
            if (ex.getHttpStatus() == 403) {
                logService.log(userId, userEmail, "DOCUMENT_ACCESS_DENIED", "UPLOADED_DOCUMENT", documentId,
                        ip, userAgent, ex.getMessage());
            }
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to retrieve document.", 500, ex);
        }
    }
}
