package com.cyberseva.dao;

import com.cyberseva.model.Admin;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

public class AdminDao {

    public Optional<Admin> findByUserId(long userId) throws SQLException {
        String sql = "SELECT a.id, a.user_id, a.employee_code, a.department, a.created_at, u.full_name, u.email "
                + "FROM admins a JOIN users u ON a.user_id = u.id WHERE a.user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Admin a = new Admin();
                a.setId(rs.getLong("id"));
                a.setUserId(rs.getLong("user_id"));
                a.setEmployeeCode(rs.getString("employee_code"));
                a.setDepartment(rs.getString("department"));
                Timestamp created = rs.getTimestamp("created_at");
                a.setCreatedAt(created != null ? created.toLocalDateTime() : null);
                a.setFullName(rs.getString("full_name"));
                a.setEmail(rs.getString("email"));
                return Optional.of(a);
            }
        }
    }
}
