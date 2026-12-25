package com.cyberseva.dao;

import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.ServiceRequest;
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

public class ServiceRequestDao {

    public long insert(Connection conn, ServiceRequest req) throws SQLException {
        String sql = "INSERT INTO service_requests (request_number, customer_id, service_id, status, customer_notes) "
                + "VALUES (?, ?, ?, 'PENDING', ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, req.getRequestNumber());
            ps.setLong(2, req.getCustomerId());
            ps.setLong(3, req.getServiceId());
            ps.setString(4, req.getCustomerNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Creating service request failed, no ID returned.");
            }
        }
    }

    public Optional<ServiceRequest> findById(long id) throws SQLException {
        String sql = baseSelect() + " WHERE sr.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<ServiceRequest> findByCustomerId(long customerId) throws SQLException {
        String sql = baseSelect() + " WHERE sr.customer_id = ? ORDER BY sr.created_at DESC";
        List<ServiceRequest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<ServiceRequest> findByCafeId(long cafeId) throws SQLException {
        String sql = baseSelect() + " WHERE sr.assigned_cafe_id = ? ORDER BY sr.updated_at DESC";
        List<ServiceRequest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, cafeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<ServiceRequest> findAll(RequestStatus filterStatus) throws SQLException {
        String sql = filterStatus == null
                ? baseSelect() + " ORDER BY sr.created_at DESC"
                : baseSelect() + " WHERE sr.status = ? ORDER BY sr.created_at DESC";
        List<ServiceRequest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filterStatus != null) {
                ps.setString(1, filterStatus.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public void assignToCafe(Connection conn, long requestId, long cafeId, long adminId, String remarks) throws SQLException {
        String sql = "UPDATE service_requests SET assigned_cafe_id = ?, assigned_by = ?, assigned_at = ?, "
                + "status = 'ASSIGNED', admin_remarks = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, cafeId);
            ps.setLong(2, adminId);
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(4, remarks);
            ps.setLong(5, requestId);
            ps.executeUpdate();
        }
    }

    public void updateStatusByAdmin(Connection conn, long requestId, RequestStatus status, String remarks) throws SQLException {
        String sql = "UPDATE service_requests SET status = ?, admin_remarks = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, remarks);
            ps.setLong(3, requestId);
            ps.executeUpdate();
        }
    }

    public void updateStatusByCafe(Connection conn, long requestId, RequestStatus status, String remarks,
                                   LocalDateTime completedAt, LocalDateTime retentionExpiresAt) throws SQLException {
        String sql = "UPDATE service_requests SET status = ?, cafe_remarks = ?, completed_at = ?, "
                + "retention_expires_at = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, remarks);
            ps.setTimestamp(3, completedAt != null ? Timestamp.valueOf(completedAt) : null);
            ps.setTimestamp(4, retentionExpiresAt != null ? Timestamp.valueOf(retentionExpiresAt) : null);
            ps.setLong(5, requestId);
            ps.executeUpdate();
        }
    }

    public long countByStatus(RequestStatus status) throws SQLException {
        String sql = status == null
                ? "SELECT COUNT(*) FROM service_requests"
                : "SELECT COUNT(*) FROM service_requests WHERE status = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (status != null) {
                ps.setString(1, status.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private String baseSelect() {
        return "SELECT sr.id, sr.request_number, sr.customer_id, sr.service_id, sr.assigned_cafe_id, "
                + "sr.assigned_by, sr.assigned_at, sr.status, sr.customer_notes, sr.admin_remarks, sr.cafe_remarks, "
                + "sr.retention_expires_at, sr.created_at, sr.updated_at, sr.completed_at, "
                + "cu.full_name AS customer_name, cu.email AS customer_email, cu.mobile AS customer_mobile, cu.id AS customer_user_id, "
                + "s.name AS service_name, s.code AS service_code, "
                + "cc.cafe_name AS cafe_name, cc.city AS cafe_city, cc.business_address AS cafe_address, "
                + "cc.owner_user_id AS cafe_owner_user_id, ou.mobile AS cafe_mobile, "
                + "CASE WHEN a.id IS NOT NULL AND a.is_deleted = FALSE THEN TRUE ELSE FALSE END AS has_ack "
                + "FROM service_requests sr "
                + "JOIN customers c ON sr.customer_id = c.id "
                + "JOIN users cu ON c.user_id = cu.id "
                + "JOIN services s ON sr.service_id = s.id "
                + "LEFT JOIN cyber_cafes cc ON sr.assigned_cafe_id = cc.id "
                + "LEFT JOIN users ou ON cc.owner_user_id = ou.id "
                + "LEFT JOIN acknowledgements a ON a.request_id = sr.id";
    }

    private ServiceRequest mapRow(ResultSet rs) throws SQLException {
        ServiceRequest r = new ServiceRequest();
        r.setId(rs.getLong("id"));
        r.setRequestNumber(rs.getString("request_number"));
        r.setCustomerId(rs.getLong("customer_id"));
        r.setServiceId(rs.getLong("service_id"));
        long cafeId = rs.getLong("assigned_cafe_id");
        r.setAssignedCafeId(rs.wasNull() ? null : cafeId);
        long assignedBy = rs.getLong("assigned_by");
        r.setAssignedBy(rs.wasNull() ? null : assignedBy);
        Timestamp assignedAt = rs.getTimestamp("assigned_at");
        r.setAssignedAt(assignedAt != null ? assignedAt.toLocalDateTime() : null);
        r.setStatus(RequestStatus.valueOf(rs.getString("status")));
        r.setCustomerNotes(rs.getString("customer_notes"));
        r.setAdminRemarks(rs.getString("admin_remarks"));
        r.setCafeRemarks(rs.getString("cafe_remarks"));
        Timestamp ret = rs.getTimestamp("retention_expires_at");
        r.setRetentionExpiresAt(ret != null ? ret.toLocalDateTime() : null);
        Timestamp created = rs.getTimestamp("created_at");
        r.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        Timestamp updated = rs.getTimestamp("updated_at");
        r.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        Timestamp completed = rs.getTimestamp("completed_at");
        r.setCompletedAt(completed != null ? completed.toLocalDateTime() : null);
        r.setCustomerName(rs.getString("customer_name"));
        r.setCustomerEmail(rs.getString("customer_email"));
        r.setCustomerMobile(rs.getString("customer_mobile"));
        r.setCustomerUserId(rs.getLong("customer_user_id"));
        r.setServiceName(rs.getString("service_name"));
        r.setServiceCode(rs.getString("service_code"));
        r.setAssignedCafeName(rs.getString("cafe_name"));
        r.setAssignedCafeCity(rs.getString("cafe_city"));
        r.setAssignedCafeAddress(rs.getString("cafe_address"));
        r.setAssignedCafeMobile(rs.getString("cafe_mobile"));
        long cafeOwnerUid = rs.getLong("cafe_owner_user_id");
        r.setAssignedCafeOwnerUserId(rs.wasNull() ? null : cafeOwnerUid);
        r.setHasAcknowledgement(rs.getBoolean("has_ack"));
        return r;
    }
}
