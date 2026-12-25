package com.cyberseva.dao;

import com.cyberseva.model.Service;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ServiceDao {

    public List<Service> findAll(boolean activeOnly) throws SQLException {
        String sql = activeOnly
                ? baseSelect() + " WHERE is_active = TRUE ORDER BY category ASC, name ASC"
                : baseSelect() + " ORDER BY is_active DESC, category ASC, name ASC";
        List<Service> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Optional<Service> findById(long id) throws SQLException {
        String sql = baseSelect() + " WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Service> findByCode(String code) throws SQLException {
        String sql = baseSelect() + " WHERE code = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public long insert(Service s) throws SQLException {
        String sql = "INSERT INTO services (code, name, category, description, eligibility_criteria, "
                + "instructions, service_fee, estimated_days, is_active, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getCode());
            ps.setString(2, s.getName());
            ps.setString(3, s.getCategory());
            ps.setString(4, s.getDescription());
            ps.setString(5, s.getEligibilityCriteria());
            ps.setString(6, s.getInstructions());
            ps.setBigDecimal(7, s.getServiceFee());
            ps.setInt(8, s.getEstimatedDays());
            ps.setBoolean(9, s.isActive());
            if (s.getCreatedBy() != null) {
                ps.setLong(10, s.getCreatedBy());
            } else {
                ps.setNull(10, Types.BIGINT);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Creating service failed, no ID returned.");
            }
        }
    }

    public void update(Service s) throws SQLException {
        String sql = "UPDATE services SET name = ?, category = ?, description = ?, eligibility_criteria = ?, "
                + "instructions = ?, service_fee = ?, estimated_days = ?, is_active = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getName());
            ps.setString(2, s.getCategory());
            ps.setString(3, s.getDescription());
            ps.setString(4, s.getEligibilityCriteria());
            ps.setString(5, s.getInstructions());
            ps.setBigDecimal(6, s.getServiceFee());
            ps.setInt(7, s.getEstimatedDays());
            ps.setBoolean(8, s.isActive());
            ps.setLong(9, s.getId());
            ps.executeUpdate();
        }
    }

    public void setActive(long id, boolean active) throws SQLException {
        String sql = "UPDATE services SET is_active = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public long countActive() throws SQLException {
        String sql = "SELECT COUNT(*) FROM services WHERE is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private String baseSelect() {
        return "SELECT id, code, name, category, description, eligibility_criteria, instructions, "
                + "service_fee, estimated_days, is_active, created_by, created_at, updated_at FROM services";
    }

    private Service mapRow(ResultSet rs) throws SQLException {
        Service s = new Service();
        s.setId(rs.getLong("id"));
        s.setCode(rs.getString("code"));
        s.setName(rs.getString("name"));
        s.setCategory(rs.getString("category"));
        s.setDescription(rs.getString("description"));
        s.setEligibilityCriteria(rs.getString("eligibility_criteria"));
        s.setInstructions(rs.getString("instructions"));
        s.setServiceFee(rs.getBigDecimal("service_fee"));
        s.setEstimatedDays(rs.getInt("estimated_days"));
        s.setActive(rs.getBoolean("is_active"));
        long createdBy = rs.getLong("created_by");
        s.setCreatedBy(rs.wasNull() ? null : createdBy);
        Timestamp created = rs.getTimestamp("created_at");
        s.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        Timestamp updated = rs.getTimestamp("updated_at");
        s.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        return s;
    }
}
