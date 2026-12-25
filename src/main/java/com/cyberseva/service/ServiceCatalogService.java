package com.cyberseva.service;

import com.cyberseva.dao.ServiceDao;
import com.cyberseva.dao.ServiceRequiredDocumentDao;
import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.exception.ResourceNotFoundException;
import com.cyberseva.exception.UnauthorizedException;
import com.cyberseva.exception.ValidationException;
import com.cyberseva.model.Role;
import com.cyberseva.model.Service;
import com.cyberseva.model.ServiceRequiredDocument;
import com.cyberseva.security.InputValidator;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Manages the dynamic service catalog and per-service document requirements stored in MySQL.
 * Zero hardcoded document requirements inside Servlets.
 */
public class ServiceCatalogService {
    private final ServiceDao serviceDao = new ServiceDao();
    private final ServiceRequiredDocumentDao reqDocDao = new ServiceRequiredDocumentDao();
    private final ActivityLogService logService = new ActivityLogService();

    public List<Service> listActiveServices() {
        try {
            List<Service> list = serviceDao.findAll(true);
            for (Service s : list) {
                s.setRequiredDocuments(reqDocDao.findByServiceId(s.getId(), true));
            }
            return list;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load services.", 500, ex);
        }
    }

    public List<Service> listAllServicesForAdmin() {
        try {
            List<Service> list = serviceDao.findAll(false);
            for (Service s : list) {
                s.setRequiredDocuments(reqDocDao.findByServiceId(s.getId(), false));
            }
            return list;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load services.", 500, ex);
        }
    }

    public Service getServiceWithDocuments(long serviceId, boolean activeDocsOnly) {
        try {
            Service s = serviceDao.findById(serviceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
            s.setRequiredDocuments(reqDocDao.findByServiceId(serviceId, activeDocsOnly));
            return s;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load service details.", 500, ex);
        }
    }

    public List<ServiceRequiredDocument> getRequiredDocuments(long serviceId, boolean activeOnly) {
        try {
            return reqDocDao.findByServiceId(serviceId, activeOnly);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load document requirements.", 500, ex);
        }
    }

    public long createService(Role actorRole, long actorUserId, Long adminId, String actorEmail,
                              String code, String name, String category, String description,
                              String eligibility, String instructions, String feeRaw, String daysRaw,
                              String ip, String userAgent) {
        requireAdmin(actorRole);
        String validCode = InputValidator.requireCode(code, "Service code");
        String validName = InputValidator.requireNonBlank(name, "Service name", 150);
        String validCategory = InputValidator.requireNonBlank(category, "Category", 80);
        String validDesc = InputValidator.requireNonBlank(description, "Description", 2000);
        String validEligibility = InputValidator.requireNonBlank(eligibility, "Eligibility criteria", 2000);
        String validInstructions = InputValidator.requireNonBlank(instructions, "Instructions", 2000);
        BigDecimal fee = InputValidator.requireNonNegativeAmount(feeRaw, "Service fee");
        int days = InputValidator.requireIntInRange(daysRaw, "Estimated days", 1, 90);

        try {
            if (serviceDao.findByCode(validCode).isPresent()) {
                throw new ValidationException("A service with code '" + validCode + "' already exists.");
            }
            Service s = new Service();
            s.setCode(validCode);
            s.setName(validName);
            s.setCategory(validCategory);
            s.setDescription(validDesc);
            s.setEligibilityCriteria(validEligibility);
            s.setInstructions(validInstructions);
            s.setServiceFee(fee);
            s.setEstimatedDays(days);
            s.setActive(true);
            s.setCreatedBy(adminId);
            long id = serviceDao.insert(s);
            logService.log(actorUserId, actorEmail, "SERVICE_CREATED", "SERVICE", id, ip, userAgent,
                    "Created service " + validCode);
            return id;
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to create service.", 500, ex);
        }
    }

    public void updateService(Role actorRole, long actorUserId, String actorEmail,
                              long serviceId, String name, String category, String description,
                              String eligibility, String instructions, String feeRaw, String daysRaw,
                              boolean active, String ip, String userAgent) {
        requireAdmin(actorRole);
        try {
            Service s = serviceDao.findById(serviceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
            s.setName(InputValidator.requireNonBlank(name, "Service name", 150));
            s.setCategory(InputValidator.requireNonBlank(category, "Category", 80));
            s.setDescription(InputValidator.requireNonBlank(description, "Description", 2000));
            s.setEligibilityCriteria(InputValidator.requireNonBlank(eligibility, "Eligibility criteria", 2000));
            s.setInstructions(InputValidator.requireNonBlank(instructions, "Instructions", 2000));
            s.setServiceFee(InputValidator.requireNonNegativeAmount(feeRaw, "Service fee"));
            s.setEstimatedDays(InputValidator.requireIntInRange(daysRaw, "Estimated days", 1, 90));
            s.setActive(active);
            serviceDao.update(s);
            logService.log(actorUserId, actorEmail, "SERVICE_UPDATED", "SERVICE", serviceId, ip, userAgent,
                    "Updated service " + s.getCode() + " active=" + active);
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to update service.", 500, ex);
        }
    }

    public void toggleServiceActive(Role actorRole, long actorUserId, String actorEmail,
                                    long serviceId, boolean active, String ip, String userAgent) {
        requireAdmin(actorRole);
        try {
            serviceDao.setActive(serviceId, active);
            logService.log(actorUserId, actorEmail, active ? "SERVICE_ACTIVATED" : "SERVICE_DEACTIVATED",
                    "SERVICE", serviceId, ip, userAgent, "Set active=" + active);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to update service status.", 500, ex);
        }
    }

    public long addRequiredDocument(Role actorRole, long actorUserId, String actorEmail,
                                    long serviceId, String docCode, String docName, boolean mandatory,
                                    String allowedTypes, String maxSizeKbRaw, String instructions,
                                    String displayOrderRaw, String ip, String userAgent) {
        requireAdmin(actorRole);
        String validCode = InputValidator.requireCode(docCode, "Document code");
        String validName = InputValidator.requireNonBlank(docName, "Document name", 150);
        String validTypes = InputValidator.normalizeAllowedTypes(allowedTypes);
        int maxKb = InputValidator.requireIntInRange(maxSizeKbRaw, "Max file size (KB)", 50, 5120);
        String validInstr = InputValidator.optionalText(instructions, "Document instructions", 500);
        int order = InputValidator.requireIntInRange(displayOrderRaw, "Display order", 1, 100);

        try {
            serviceDao.findById(serviceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
            ServiceRequiredDocument doc = new ServiceRequiredDocument();
            doc.setServiceId(serviceId);
            doc.setDocumentCode(validCode);
            doc.setDocumentName(validName);
            doc.setMandatory(mandatory);
            doc.setAllowedTypes(validTypes);
            doc.setMaxSizeKb(maxKb);
            doc.setInstructions(validInstr);
            doc.setDisplayOrder(order);
            doc.setActive(true);
            long id = reqDocDao.insert(doc);
            logService.log(actorUserId, actorEmail, "DOC_REQ_ADDED", "SERVICE_REQUIRED_DOC", id, ip, userAgent,
                    "serviceId=" + serviceId + ", code=" + validCode + ", mandatory=" + mandatory);
            return id;
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062 || (ex.getSQLState() != null && ex.getSQLState().startsWith("23"))) {
                throw new ValidationException("A document requirement with code '" + validCode + "' already exists for this service.");
            }
            throw new CyberSevaException("Failed to add required document.", 500, ex);
        }
    }

    public void updateRequiredDocument(Role actorRole, long actorUserId, String actorEmail,
                                       long docId, String docName, boolean mandatory, String allowedTypes,
                                       String maxSizeKbRaw, String instructions, String displayOrderRaw,
                                       boolean active, String ip, String userAgent) {
        requireAdmin(actorRole);
        try {
            ServiceRequiredDocument doc = reqDocDao.findById(docId)
                    .orElseThrow(() -> new ResourceNotFoundException("Document requirement not found."));
            doc.setDocumentName(InputValidator.requireNonBlank(docName, "Document name", 150));
            doc.setMandatory(mandatory);
            doc.setAllowedTypes(InputValidator.normalizeAllowedTypes(allowedTypes));
            doc.setMaxSizeKb(InputValidator.requireIntInRange(maxSizeKbRaw, "Max file size (KB)", 50, 5120));
            doc.setInstructions(InputValidator.optionalText(instructions, "Document instructions", 500));
            doc.setDisplayOrder(InputValidator.requireIntInRange(displayOrderRaw, "Display order", 1, 100));
            doc.setActive(active);
            reqDocDao.update(doc);
            logService.log(actorUserId, actorEmail, "DOC_REQ_UPDATED", "SERVICE_REQUIRED_DOC", docId, ip, userAgent,
                    "Updated doc requirement mandatory=" + mandatory + ", active=" + active);
        } catch (CyberSevaException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to update document requirement.", 500, ex);
        }
    }

    public void toggleRequiredDocument(Role actorRole, long actorUserId, String actorEmail,
                                       long docId, boolean active, String ip, String userAgent) {
        requireAdmin(actorRole);
        try {
            reqDocDao.setActive(docId, active);
            logService.log(actorUserId, actorEmail, active ? "DOC_REQ_ACTIVATED" : "DOC_REQ_DEACTIVATED",
                    "SERVICE_REQUIRED_DOC", docId, ip, userAgent, "active=" + active);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to update document requirement status.", 500, ex);
        }
    }

    private void requireAdmin(Role role) {
        if (role != Role.ADMIN) {
            throw new UnauthorizedException("Administrator privileges are required for this action.");
        }
    }
}
