package com.cyberseva.dao;

import com.cyberseva.model.ServiceRequiredDocument;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ServiceRequiredDocumentDao {

    public List<ServiceRequiredDocument> findByServiceId(long serviceId, boolean activeOnly) throws SQLException {
        String sql = activeOnly
                ? baseSelect() + " WHERE service_id = ? AND is_active = TRUE ORDER BY display_order ASC, id ASC"
                : baseSelect() + " WHERE service_id = ? ORDER BY is_active DESC, display_order ASC, id ASC";
        List<ServiceRequiredDocument> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, serviceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<ServiceRequiredDocument> findById(long id) throws SQLException {
        String sql = baseSelect() + " WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public long insert(ServiceRequiredDocument doc) throws SQLException {
        String sql = "INSERT INTO service_required_documents "
                + "(service_id, document_code, document_name, is_mandatory, allowed_types, max_size_kb, "
                + "instructions, display_order, is_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, doc.getServiceId());
            ps.setString(2, doc.getDocumentCode());
            ps.setString(3, doc.getDocumentName());
            ps.setBoolean(4, doc.isMandatory());
            ps.setString(5, doc.getAllowedTypes());
            ps.setInt(6, doc.getMaxSizeKb());
            ps.setString(7, doc.getInstructions());
            ps.setInt(8, doc.getDisplayOrder());
            ps.setBoolean(9, doc.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Creating required document failed, no ID returned.");
            }
        }
    }

    public void update(ServiceRequiredDocument doc) throws SQLException {
        String sql = "UPDATE service_required_documents SET document_name = ?, is_mandatory = ?, "
                + "allowed_types = ?, max_size_kb = ?, instructions = ?, display_order = ?, is_active = ? "
                + "WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doc.getDocumentName());
            ps.setBoolean(2, doc.isMandatory());
            ps.setString(3, doc.getAllowedTypes());
            ps.setInt(4, doc.getMaxSizeKb());
            ps.setString(5, doc.getInstructions());
            ps.setInt(6, doc.getDisplayOrder());
            ps.setBoolean(7, doc.isActive());
            ps.setLong(8, doc.getId());
            ps.executeUpdate();
        }
    }

    public void setActive(long id, boolean active) throws SQLException {
        String sql = "UPDATE service_required_documents SET is_active = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private String baseSelect() {
        return "SELECT id, service_id, document_code, document_name, is_mandatory, allowed_types, "
                + "max_size_kb, instructions, display_order, is_active, created_at, updated_at "
                + "FROM service_required_documents";
    }

    private ServiceRequiredDocument mapRow(ResultSet rs) throws SQLException {
        ServiceRequiredDocument d = new ServiceRequiredDocument();
        d.setId(rs.getLong("id"));
        d.setServiceId(rs.getLong("service_id"));
        d.setDocumentCode(rs.getString("document_code"));
        d.setDocumentName(rs.getString("document_name"));
        d.setMandatory(rs.getBoolean("is_mandatory"));
        d.setAllowedTypes(rs.getString("allowed_types"));
        d.setMaxSizeKb(rs.getInt("max_size_kb"));
        d.setInstructions(rs.getString("instructions"));
        d.setDisplayOrder(rs.getInt("display_order"));
        d.setActive(rs.getBoolean("is_active"));
        Timestamp created = rs.getTimestamp("created_at");
        d.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        Timestamp updated = rs.getTimestamp("updated_at");
        d.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        return d;
    }
}
