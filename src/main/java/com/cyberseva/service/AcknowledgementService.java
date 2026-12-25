package com.cyberseva.service;

import com.cyberseva.dao.AcknowledgementDao;
import com.cyberseva.dao.ServiceRequestDao;
import com.cyberseva.dao.UploadedDocumentDao;
import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.exception.ResourceNotFoundException;
import com.cyberseva.exception.SecurityViolationException;
import com.cyberseva.exception.UnauthorizedException;
import com.cyberseva.model.Acknowledgement;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.Role;
import com.cyberseva.model.ServiceRequest;
import com.cyberseva.security.InputValidator;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class AcknowledgementService {
    private final AcknowledgementDao ackDao = new AcknowledgementDao();
    private final ServiceRequestDao requestDao = new ServiceRequestDao();
    private final UploadedDocumentDao docDao = new UploadedDocumentDao();
    private final NotificationService notificationService = new NotificationService();
    private final ActivityLogService logService = new ActivityLogService();

    public record AckDownloadBundle(Acknowledgement metadata, Path safeFilePath) {
    }

    public long uploadAcknowledgement(Role role, long actorUserId, long cafeId, String actorEmail,
                                      long requestId, String referenceNumber, String remarks,
                                      String originalFilename, String contentType, InputStream stream,
                                      String ip, String userAgent) {
        if (role != Role.CAFE_OWNER) {
            throw new UnauthorizedException("Only the assigned cyber café owner can upload acknowledgements.");
        }
        String validRef = InputValidator.requireNonBlank(referenceNumber, "Acknowledgement reference number", 100);
        String validRemarks = InputValidator.optionalText(remarks, "Remarks", 1000);
        Path uploadRoot = AppConfig.getUploadBaseDir();
        String relPath = null;

        try {
            ServiceRequest req = requestDao.findById(requestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
            ServiceRequestService.assertRequestAccess(req, role, null, cafeId);

            if (req.getStatus() != RequestStatus.ASSIGNED && req.getStatus() != RequestStatus.IN_PROGRESS) {
                throw new SecurityViolationException("Acknowledgements can only be uploaded for ASSIGNED or IN_PROGRESS requests.");
            }
            if (ackDao.findByRequestId(requestId).isPresent()) {
                throw new CyberSevaException("An acknowledgement has already been uploaded for this request.", 409);
            }

            FileUploadUtil.StoredFile stored = FileUploadUtil.storeSecurely(
                    uploadRoot, originalFilename, contentType, stream,
                    AppConfig.getMaxFileSizeBytes(), Set.of("PDF", "JPG", "PNG"));
            relPath = stored.relativeStoragePath();

            try (Connection conn = DatabaseConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    Acknowledgement ack = new Acknowledgement();
                    ack.setRequestId(requestId);
                    ack.setCafeId(cafeId);
                    ack.setReferenceNumber(validRef);
                    ack.setStoredFilename(stored.storedFilename());
                    ack.setOriginalFilenameSanitized(stored.sanitizedOriginalName());
                    ack.setContentType(stored.contentType());
                    ack.setFileSizeBytes(stored.fileSizeBytes());
                    ack.setSha256Checksum(stored.sha256Checksum());
                    ack.setStorageRelativePath(stored.relativeStoragePath());
                    ack.setRemarks(validRemarks);
                    ack.setUploadedByUserId(actorUserId);
                    long ackId = ackDao.insert(conn, ack);

                    // Atomically mark request COMPLETED and apply retention expiration window
                    LocalDateTime now = LocalDateTime.now();
                    LocalDateTime retentionExpiry = now.plusDays(AppConfig.getRetentionDaysAfterCompletion());
                    requestDao.updateStatusByCafe(conn, requestId, RequestStatus.COMPLETED, validRemarks, now, retentionExpiry);
                    docDao.shortenAccessExpiryForRequest(conn, requestId, retentionExpiry);

                    notificationService.notify(conn, req.getCustomerUserId(), requestId,
                            "Acknowledgement Available",
                            "Your request " + req.getRequestNumber() + " (" + req.getServiceName()
                                    + ") is COMPLETED. Acknowledgement ref: " + validRef + " is ready to download.");

                    logService.log(conn, actorUserId, actorEmail, "ACKNOWLEDGEMENT_UPLOADED",
                            "ACKNOWLEDGEMENT", ackId, ip, userAgent,
                            "requestId=" + requestId + ", ref=" + validRef);
                    conn.commit();
                    return ackId;
                } catch (Exception ex) {
                    conn.rollback();
                    FileUploadUtil.deleteSafely(uploadRoot, relPath);
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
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
            throw new CyberSevaException("Failed to upload acknowledgement.", 500, ex);
        }
    }

    public Optional<Acknowledgement> findForRequest(long requestId, Role role, Long customerId, Long cafeId) {
        try {
            ServiceRequest req = requestDao.findById(requestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
            ServiceRequestService.assertRequestAccess(req, role, customerId, cafeId);
            return ackDao.findByRequestId(requestId);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load acknowledgement.", 500, ex);
        }
    }

    public AckDownloadBundle authorizeAndLocate(long ackId, Role role, long userId, String userEmail,
                                                Long customerId, Long cafeId, String ip, String userAgent) {
        try {
            Acknowledgement ack = ackDao.findById(ackId)
                    .orElseThrow(() -> new ResourceNotFoundException("Acknowledgement not found."));
            ServiceRequest req = requestDao.findById(ack.getRequestId())
                    .orElseThrow(() -> new ResourceNotFoundException("Associated service request not found."));
            ServiceRequestService.assertRequestAccess(req, role, customerId, cafeId);
            if (ack.isDeleted()) {
                throw new ResourceNotFoundException("Acknowledgement file is no longer available.");
            }
            Path safePath = FileUploadUtil.resolveSafePath(AppConfig.getUploadBaseDir(), ack.getStorageRelativePath());
            if (!Files.isRegularFile(safePath)) {
                throw new ResourceNotFoundException("Acknowledgement file could not be located.");
            }
            logService.log(userId, userEmail, "ACKNOWLEDGEMENT_DOWNLOADED", "ACKNOWLEDGEMENT", ackId,
                    ip, userAgent, "requestId=" + req.getId());
            return new AckDownloadBundle(ack, safePath);
        } catch (CyberSevaException ex) {
            if (ex.getHttpStatus() == 403) {
                logService.log(userId, userEmail, "ACKNOWLEDGEMENT_ACCESS_DENIED", "ACKNOWLEDGEMENT", ackId,
                        ip, userAgent, ex.getMessage());
            }
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load acknowledgement.", 500, ex);
        }
    }

    public List<Acknowledgement> listAllForAdmin(Role role) {
        if (role != Role.ADMIN) {
            throw new UnauthorizedException("Admin access required.");
        }
        try {
            return ackDao.findAll();
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load acknowledgements.", 500, ex);
        }
    }
}
