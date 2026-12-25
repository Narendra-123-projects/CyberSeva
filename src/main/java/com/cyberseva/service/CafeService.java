package com.cyberseva.service;

import com.cyberseva.dao.CyberCafeDao;
import com.cyberseva.dao.UserDao;
import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.exception.ResourceNotFoundException;
import com.cyberseva.exception.UnauthorizedException;
import com.cyberseva.model.ApprovalStatus;
import com.cyberseva.model.CyberCafe;
import com.cyberseva.model.Role;
import com.cyberseva.model.UserStatus;
import com.cyberseva.security.InputValidator;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class CafeService {
    private final CyberCafeDao cafeDao = new CyberCafeDao();
    private final UserDao userDao = new UserDao();
    private final NotificationService notificationService = new NotificationService();
    private final ActivityLogService logService = new ActivityLogService();

    public List<CyberCafe> listAll() {
        try {
            return cafeDao.findAll();
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load cyber cafés.", 500, ex);
        }
    }

    public List<CyberCafe> listApproved() {
        try {
            return cafeDao.findByApprovalStatus(ApprovalStatus.APPROVED);
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load approved cyber cafés.", 500, ex);
        }
    }

    public CyberCafe getById(long cafeId) {
        try {
            return cafeDao.findById(cafeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Cyber café not found."));
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load cyber café.", 500, ex);
        }
    }

    public CyberCafe getByOwnerUserId(long ownerUserId) {
        try {
            return cafeDao.findByOwnerUserId(ownerUserId)
                    .orElseThrow(() -> new ResourceNotFoundException("Cyber café profile not found."));
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to load cyber café profile.", 500, ex);
        }
    }

    /**
     * Only ADMIN role can approve or reject cyber cafés. Owners cannot approve themselves.
     */
    public void reviewCafe(Role actorRole, long actorUserId, long adminId, String actorEmail,
                           long cafeId, ApprovalStatus decision, String rejectionReason,
                           String ip, String userAgent) {
        if (actorRole != Role.ADMIN) {
            throw new UnauthorizedException("Only administrators can approve or reject cyber cafés.");
        }
        if (decision != ApprovalStatus.APPROVED && decision != ApprovalStatus.REJECTED) {
            throw new CyberSevaException("Invalid approval decision.", 400);
        }
        String reason = decision == ApprovalStatus.REJECTED
                ? InputValidator.requireNonBlank(rejectionReason, "Rejection reason", 255)
                : null;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CyberCafe cafe = cafeDao.findById(cafeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Cyber café not found."));
                cafeDao.updateApproval(conn, cafeId, decision, adminId, reason);
                UserStatus newUserStatus = decision == ApprovalStatus.APPROVED ? UserStatus.ACTIVE : UserStatus.REJECTED;
                userDao.updateStatus(conn, cafe.getOwnerUserId(), newUserStatus);

                String title = decision == ApprovalStatus.APPROVED
                        ? "Cyber Café Approved"
                        : "Cyber Café Registration Rejected";
                String msg = decision == ApprovalStatus.APPROVED
                        ? "Your cyber café '" + cafe.getCafeName() + "' has been approved. You can now receive requests."
                        : "Your registration for '" + cafe.getCafeName() + "' was rejected. Reason: " + reason;
                notificationService.notify(conn, cafe.getOwnerUserId(), null, title, msg);

                logService.log(conn, actorUserId, actorEmail,
                        decision == ApprovalStatus.APPROVED ? "CAFE_APPROVED" : "CAFE_REJECTED",
                        "CYBER_CAFE", cafeId, ip, userAgent,
                        "Cafe=" + cafe.getCafeName() + (reason != null ? ", Reason=" + reason : ""));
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
            throw new CyberSevaException("Failed to update cyber café approval status.", 500, ex);
        }
    }

    public void updateOwnProfile(long ownerUserId, String actorEmail, String ownerName, String mobile,
                                 String cafeName, String address, String city, String pincode,
                                 String availableServices, String ip, String userAgent) {
        String validOwner = InputValidator.requireNonBlank(ownerName, "Owner name", 120);
        String validMobile = InputValidator.requireMobile(mobile);
        String validCafe = InputValidator.requireNonBlank(cafeName, "Café name", 150);
        String validAddress = InputValidator.requireNonBlank(address, "Business address", 255);
        String validCity = InputValidator.requireNonBlank(city, "City", 80);
        String validPin = InputValidator.requirePincode(pincode);
        String validServices = InputValidator.requireNonBlank(availableServices, "Available services", 500);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                userDao.updateProfile(conn, ownerUserId, validOwner, validMobile);
                // approval_status is never touched here
                cafeDao.updateProfile(conn, ownerUserId, validCafe, validAddress, validCity, validPin, validServices);
                logService.log(conn, ownerUserId, actorEmail, "CAFE_PROFILE_UPDATED", "CYBER_CAFE", ownerUserId,
                        ip, userAgent, "Café owner updated business profile");
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new CyberSevaException("Failed to update café profile.", 500, ex);
        }
    }
}
