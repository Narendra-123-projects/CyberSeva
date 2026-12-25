package com.cyberseva.service;

import com.cyberseva.dao.CyberCafeDao;
import com.cyberseva.dao.ServiceDao;
import com.cyberseva.dao.ServiceRequestDao;
import com.cyberseva.dao.ServiceRequiredDocumentDao;
import com.cyberseva.dao.UploadedDocumentDao;
import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.exception.ResourceNotFoundException;
import com.cyberseva.exception.UnauthorizedException;
import com.cyberseva.exception.ValidationException;
import com.cyberseva.model.ApprovalStatus;
import com.cyberseva.model.CyberCafe;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.Role;
import com.cyberseva.model.Service;
import com.cyberseva.model.ServiceRequest;
import com.cyberseva.model.ServiceRequiredDocument;
import com.cyberseva.model.UploadedDocument;
import com.cyberseva.security.InputValidator;
import com.cyberseva.util.AppConfig;
import com.cyberseva.util.DatabaseConnection;
import com.cyberseva.util.FileUploadUtil;
import com.cyberseva.util.RequestStatusTransition;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Orchestrates the complete end-to-end service request lifecycle with strict RBAC,
 * IDOR protection, atomic transactions, and server-side status transitions.
 */
public class ServiceRequestService {
    private final ServiceRequestDao requestDao = new ServiceRequestDao();
    private final ServiceDao serviceDao = new ServiceDao();
    private final ServiceRequiredDocumentDao reqDocDao = new ServiceRequiredDocumentDao();
    private final UploadedDocumentDao docDao = new UploadedDocumentDao();
    private final CyberCafeDao cafeDao = new CyberCafeDao();
    private final NotificationService notificationService = new NotificationService();
    private final ActivityLogService logService = new ActivityLogService();

    public record UploadPayload(
            Long requiredDocumentId,
            String originalFilename,
            String contentType,
            InputStream inputStream
    ) {
    }

    /**
     * Submits a new service request after validating all active mandatory documents from MySQL.
     * Cleans up written files automatically if the database transaction fails.
     */
    public long submitRequest(long customerId, long customerUserId, String customerEmail,
                              long serviceId, String customerNotes,
                              Map<Long, UploadPayload> uploadsByReqDocId,
                              String ip, String userAgent) {
        String notes = InputValidator.optionalText(customerNotes, "Notes", 1000);
        List<String> writtenRelativePaths = new ArrayList<>();
        Path uploadRoot = AppConfig.getUploadBaseDir();

        try {
            Service service = serviceDao.findById(serviceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Selected service was not found."));
            if (!service.isActive()) {
                throw new ValidationException("This service is currently inactive.");
            }
            List<ServiceRequiredDocument> checklist = reqDocDao.findByServiceId(serviceId, true);

            // Check mandatory documents are present
            List<String> missingMandatory = new ArrayList<>();
            for (ServiceRequiredDocument req : checklist) {
                if (req.isMandatory()) {
                    UploadPayload payload = uploadsByReqDocId.get(req.getId());
                    if (payload == null || payload.originalFilename() == null || payload.originalFilename().isBlank()) {
                        missingMandatory.add(req.getDocumentName());
                    }
                }
            }
            if (!missingMandatory.isEmpty()) {
                throw new ValidationException("Missing mandatory document(s): " + String.join(", ", missingMandatory) + ".");
            }

            // Store validated files securely outside web root before DB commit
            List<UploadedDocument> docMetadata = new ArrayList<>();
            LocalDateTime defaultExpiry = LocalDateTime.now().plusDays(AppConfig.getDocumentAccessDays());
            for (ServiceRequiredDocument req : checklist) {
                UploadPayload payload = uploadsByReqDocId.get(req.getId());
                if (payload == null || payload.originalFilename() == null || payload.originalFilename().isBlank()) {
                    continue;
                }
                Set<String> allowedTypes = Arrays.stream(req.getAllowedTypes().split(","))
                        .map(t -> t.trim().toUpperCase(Locale.ROOT))
                        .collect(Collectors.toSet());
                long maxBytes = Math.min(req.getMaxSizeKb() * 1024L, AppConfig.getMaxFileSizeBytes());

                FileUploadUtil.StoredFile stored = FileUploadUtil.storeSecurely(
                        uploadRoot,
                        payload.originalFilename(),
                        payload.contentType(),
                        payload.inputStream(),
                        maxBytes,
                        allowedTypes
                );
                writtenRelativePaths.add(stored.relativeStoragePath());

                UploadedDocument meta = new UploadedDocument();
                meta.setRequiredDocumentId(req.getId());
                meta.setUploadedByUserId(customerUserId);
                meta.setStoredFilename(stored.storedFilename());
                meta.setOriginalFilenameSanitized(stored.sanitizedOriginalName());
                meta.setContentType(stored.contentType());
                meta.setFileSizeBytes(stored.fileSizeBytes());
                meta.setSha256Checksum(stored.sha256Checksum());
                meta.setStorageRelativePath(stored.relativeStoragePath());
                meta.setAccessExpiresAt(defaultExpiry);
                docMetadata.add(meta);
            }

            try (Connection conn = DatabaseConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    ServiceRequest sr = new ServiceRequest();
                    sr.setRequestNumber(generateRequestNumber());
                    sr.setCustomerId(customerId);
                    sr.setServiceId(serviceId);
                    sr.setCustomerNotes(notes);
                    long requestId = requestDao.insert(conn, sr);

                    for (UploadedDocument meta : docMetadata) {
                        meta.setRequestId(requestId);
                        docDao.insert(conn, meta);
                    }

                    notificationService.notify(conn, customerUserId, requestId,
                            "Service Request Submitted",
                            "Your request " + sr.getRequestNumber() + " for " + service.getName()
                                    + " has been submitted and is pending admin review.");

                    logService.log(conn, customerUserId, customerEmail, "REQUEST_SUBMITTED",
                            "SERVICE_REQUEST", requestId, ip, userAgent,
                            "Request=" + sr.getRequestNumber() + ", Service=" + service.getCode()
                                    + ", Docs=" + docMetadata.size());
                    conn.commit();
                    return requestId;
                } catch (Exception ex) {
                    conn.rollback();
                    cleanupFiles(uploadRoot, writtenRelativePaths);
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            }
        } catch (CyberSevaException ex) {
            cleanupFiles(uploadRoot, writtenRelativePaths);
            throw ex;
        } catch (IOException ex) {
            cleanupFiles(uploadRoot, writtenRelativePaths);
            throw new CyberSevaException("Failed to securely store uploaded document.", 500, ex);
        } catch (SQLException ex) {
            cleanupFiles(uploadRoot, writtenRelativePaths);
            throw new CyberSevaException("Failed to submit service request.", 500, ex);
        }
    }

    /**
     * Authorizes access to a service request (blocks IDOR across customers and cafes).
     */
    public ServiceRequest getAuthorizedRequest(long requestId, Role role, Long customerId, Long cafeId) {
        try {
            ServiceRequest req = requestDao.findById(requestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
            assertRequestAccess(req, role, customerId, cafeId);
            return req;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load service request.", 500, ex);
        }
    }

    public static void assertRequestAccess(ServiceRequest req, Role role, Long customerId, Long cafeId) {
        if (role == Role.ADMIN) {
            return;
        }
        if (role == Role.CUSTOMER && customerId != null && req.getCustomerId() == customerId) {
            return;
        }
        if (role == Role.CAFE_OWNER && cafeId != null && req.getAssignedCafeId() != null
                && req.getAssignedCafeId().equals(cafeId)) {
            return;
        }
        throw new UnauthorizedException("You are not authorized to access this service request.");
    }

    public List<ServiceRequest> listForCustomer(long customerId) {
        try {
            return requestDao.findByCustomerId(customerId);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load customer requests.", 500, ex);
        }
    }

    public List<ServiceRequest> listForCafe(long cafeId) {
        try {
            return requestDao.findByCafeId(cafeId);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load assigned requests.", 500, ex);
        }
    }

    public List<ServiceRequest> listAllForAdmin(RequestStatus filter) {
        try {
            return requestDao.findAll(filter);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load service requests.", 500, ex);
        }
    }

    public void updateAdminStatus(Role role, long actorUserId, String actorEmail,
                                  long requestId, RequestStatus newStatus, String remarks,
                                  String ip, String userAgent) {
        if (role != Role.ADMIN) {
            throw new UnauthorizedException("Only administrators can review requests.");
        }
        String safeRemarks = InputValidator.optionalText(remarks, "Admin remarks", 1000);
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ServiceRequest req = requestDao.findById(requestId)
                        .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
                RequestStatusTransition.requireAllowed(Role.ADMIN, req.getStatus(), newStatus);
                requestDao.updateStatusByAdmin(conn, requestId, newStatus, safeRemarks);

                notificationService.notify(conn, req.getCustomerUserId(), requestId,
                        "Request Status Updated: " + newStatus,
                        "Your request " + req.getRequestNumber() + " status is now " + newStatus + "."
                                + (safeRemarks != null ? " Remarks: " + safeRemarks : ""));
                logService.log(conn, actorUserId, actorEmail, "REQUEST_STATUS_UPDATED",
                        "SERVICE_REQUEST", requestId, ip, userAgent,
                        req.getStatus() + " -> " + newStatus);
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to update request status.", 500, ex);
        }
    }

    public void assignToCafe(Role role, long actorUserId, long adminId, String actorEmail,
                             long requestId, long cafeId, String remarks,
                             String ip, String userAgent) {
        if (role != Role.ADMIN) {
            throw new UnauthorizedException("Only administrators can assign service requests.");
        }
        String safeRemarks = InputValidator.optionalText(remarks, "Assignment remarks", 1000);
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ServiceRequest req = requestDao.findById(requestId)
                        .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
                RequestStatusTransition.requireAllowed(Role.ADMIN, req.getStatus(), RequestStatus.ASSIGNED);

                CyberCafe cafe = cafeDao.findById(cafeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Selected cyber café not found."));
                if (cafe.getApprovalStatus() != ApprovalStatus.APPROVED) {
                    throw new ValidationException("Only APPROVED cyber cafés can receive service requests.");
                }

                requestDao.assignToCafe(conn, requestId, cafeId, adminId, safeRemarks);

                notificationService.notify(conn, req.getCustomerUserId(), requestId,
                        "Request Assigned to Cyber Café",
                        "Your request " + req.getRequestNumber() + " has been assigned to " + cafe.getCafeName()
                                + " (" + cafe.getCity() + ").");
                notificationService.notify(conn, cafe.getOwnerUserId(), requestId,
                        "New Assigned Service Request",
                        "Request " + req.getRequestNumber() + " (" + req.getServiceName() + ") has been assigned to your café.");

                logService.log(conn, actorUserId, actorEmail, "REQUEST_ASSIGNED",
                        "SERVICE_REQUEST", requestId, ip, userAgent,
                        "Assigned to cafeId=" + cafeId + " (" + cafe.getCafeName() + ")");
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to assign request.", 500, ex);
        }
    }

    public void updateCafeStatus(Role role, long actorUserId, long cafeId, String actorEmail,
                                 long requestId, RequestStatus newStatus, String remarks,
                                 String ip, String userAgent) {
        if (role != Role.CAFE_OWNER) {
            throw new UnauthorizedException("Only the assigned cyber café owner can update processing status.");
        }
        String safeRemarks = InputValidator.optionalText(remarks, "Café remarks", 1000);
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ServiceRequest req = requestDao.findById(requestId)
                        .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
                assertRequestAccess(req, role, null, cafeId);
                RequestStatusTransition.requireAllowed(Role.CAFE_OWNER, req.getStatus(), newStatus);

                LocalDateTime completedAt = null;
                LocalDateTime retentionExpiry = null;
                if (newStatus == RequestStatus.COMPLETED) {
                    completedAt = LocalDateTime.now();
                    retentionExpiry = completedAt.plusDays(AppConfig.getRetentionDaysAfterCompletion());
                    // Enforce retention policy on uploaded customer documents
                    docDao.shortenAccessExpiryForRequest(conn, requestId, retentionExpiry);
                } else if (newStatus == RequestStatus.REJECTED) {
                    retentionExpiry = LocalDateTime.now().plusDays(7);
                    docDao.shortenAccessExpiryForRequest(conn, requestId, retentionExpiry);
                }

                requestDao.updateStatusByCafe(conn, requestId, newStatus, safeRemarks, completedAt, retentionExpiry);

                notificationService.notify(conn, req.getCustomerUserId(), requestId,
                        "Request Update: " + newStatus,
                        "Your request " + req.getRequestNumber() + " was updated to " + newStatus
                                + " by " + req.getAssignedCafeName() + "."
                                + (safeRemarks != null ? " Notes: " + safeRemarks : ""));
                logService.log(conn, actorUserId, actorEmail, "CAFE_STATUS_UPDATED",
                        "SERVICE_REQUEST", requestId, ip, userAgent,
                        req.getStatus() + " -> " + newStatus);
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to update request status.", 500, ex);
        }
    }

    private String generateRequestNumber() {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        return "CS-" + LocalDate.now().getYear() + "-" + token;
    }

    private void cleanupFiles(Path root, List<String> paths) {
        for (String rel : paths) {
            FileUploadUtil.deleteSafely(root, rel);
        }
    }
}
