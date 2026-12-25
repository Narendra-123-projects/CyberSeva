package com.cyberseva.dao;

import com.cyberseva.model.ApprovalStatus;
import com.cyberseva.model.CyberCafe;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CyberCafeDao {

    public long insert(Connection conn, CyberCafe cafe) throws SQLException {
        // Always defaults approval_status to PENDING server-side (ignores any untrusted client value).
        String sql = "INSERT INTO cyber_cafes (owner_user_id, cafe_name, business_address, city, pincode, "
                + "available_services, verification_info, license_number, approval_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, cafe.getOwnerUserId());
            ps.setString(2, cafe.getCafeName());
            ps.setString(3, cafe.getBusinessAddress());
            ps.setString(4, cafe.getCity());
            ps.setString(5, cafe.getPincode());
            ps.setString(6, cafe.getAvailableServices());
            ps.setString(7, cafe.getVerificationInfo());
            ps.setString(8, cafe.getLicenseNumber());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Creating cyber cafe failed, no ID returned.");
            }
        }
    }

    public Optional<CyberCafe> findById(long id) throws SQLException {
        String sql = baseSelect() + " WHERE cc.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<CyberCafe> findByOwnerUserId(long ownerUserId) throws SQLException {
        String sql = baseSelect() + " WHERE cc.owner_user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ownerUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<CyberCafe> findAll() throws SQLException {
        String sql = baseSelect() + " ORDER BY CASE cc.approval_status WHEN 'PENDING' THEN 0 WHEN 'APPROVED' THEN 1 ELSE 2 END, cc.created_at DESC";
        List<CyberCafe> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<CyberCafe> findByApprovalStatus(ApprovalStatus status) throws SQLException {
        String sql = baseSelect() + " WHERE cc.approval_status = ? ORDER BY cc.cafe_name ASC";
        List<CyberCafe> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public void updateApproval(Connection conn, long cafeId, ApprovalStatus status, long adminId, String rejectionReason)
            throws SQLException {
        String sql = "UPDATE cyber_cafes SET approval_status = ?, approved_by = ?, approved_at = ?, rejection_reason = ? "
                + "WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, adminId);
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(4, rejectionReason);
            ps.setLong(5, cafeId);
            ps.executeUpdate();
        }
    }

    public void updateProfile(Connection conn, long ownerUserId, String cafeName, String address,
                              String city, String pincode, String availableServices) throws SQLException {
        // Deliberately excludes approval_status, approved_by, approved_at.
        String sql = "UPDATE cyber_cafes SET cafe_name = ?, business_address = ?, city = ?, pincode = ?, "
                + "available_services = ? WHERE owner_user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cafeName);
            ps.setString(2, address);
            ps.setString(3, city);
            ps.setString(4, pincode);
            ps.setString(5, availableServices);
            ps.setLong(6, ownerUserId);
            ps.executeUpdate();
        }
    }

    public long countByStatus(ApprovalStatus status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM cyber_cafes WHERE approval_status = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private String baseSelect() {
        return "SELECT cc.id, cc.owner_user_id, cc.cafe_name, cc.business_address, cc.city, cc.pincode, "
                + "cc.available_services, cc.verification_info, cc.license_number, cc.approval_status, "
                + "cc.approved_by, cc.approved_at, cc.rejection_reason, cc.created_at, cc.updated_at, "
                + "u.full_name AS owner_name, u.email AS owner_email, u.mobile AS owner_mobile "
                + "FROM cyber_cafes cc JOIN users u ON cc.owner_user_id = u.id";
    }

    private CyberCafe mapRow(ResultSet rs) throws SQLException {
        CyberCafe c = new CyberCafe();
        c.setId(rs.getLong("id"));
        c.setOwnerUserId(rs.getLong("owner_user_id"));
        c.setCafeName(rs.getString("cafe_name"));
        c.setBusinessAddress(rs.getString("business_address"));
        c.setCity(rs.getString("city"));
        c.setPincode(rs.getString("pincode"));
        c.setAvailableServices(rs.getString("available_services"));
        c.setVerificationInfo(rs.getString("verification_info"));
        c.setLicenseNumber(rs.getString("license_number"));
        c.setApprovalStatus(ApprovalStatus.valueOf(rs.getString("approval_status")));
        long approver = rs.getLong("approved_by");
        c.setApprovedBy(rs.wasNull() ? null : approver);
        Timestamp approvedAt = rs.getTimestamp("approved_at");
        c.setApprovedAt(approvedAt != null ? approvedAt.toLocalDateTime() : null);
        c.setRejectionReason(rs.getString("rejection_reason"));
        Timestamp created = rs.getTimestamp("created_at");
        c.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        Timestamp updated = rs.getTimestamp("updated_at");
        c.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        c.setOwnerName(rs.getString("owner_name"));
        c.setOwnerEmail(rs.getString("owner_email"));
        c.setOwnerMobile(rs.getString("owner_mobile"));
        return c;
    }
}
