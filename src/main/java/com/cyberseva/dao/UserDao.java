package com.cyberseva.dao;

import com.cyberseva.model.Role;
import com.cyberseva.model.User;
import com.cyberseva.model.UserStatus;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

public class UserDao {

    public Optional<User> findByEmail(String email) throws SQLException {
        String sql = "SELECT id, email, password_hash, full_name, mobile, role, status, "
                + "failed_login_attempts, lock_until, created_at, updated_at "
                + "FROM users WHERE email = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<User> findById(long id) throws SQLException {
        String sql = "SELECT id, email, password_hash, full_name, mobile, role, status, "
                + "failed_login_attempts, lock_until, created_at, updated_at "
                + "FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public boolean emailExists(Connection conn, String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insert(Connection conn, User user) throws SQLException {
        String sql = "INSERT INTO users (email, password_hash, full_name, mobile, role, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getFullName());
            ps.setString(4, user.getMobile());
            ps.setString(5, user.getRole().name());
            ps.setString(6, user.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Creating user failed, no ID returned.");
            }
        }
    }

    public void updateProfile(Connection conn, long userId, String fullName, String mobile) throws SQLException {
        // Deliberately excludes role and status columns to prevent privilege escalation / mass assignment.
        String sql = "UPDATE users SET full_name = ?, mobile = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, mobile);
            ps.setLong(3, userId);
            ps.executeUpdate();
        }
    }

    public void updateStatus(Connection conn, long userId, UserStatus status) throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    public void updateLoginFailure(long userId, int attempts, LocalDateTime lockUntil) throws SQLException {
        String sql = "UPDATE users SET failed_login_attempts = ?, lock_until = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, attempts);
            ps.setTimestamp(2, lockUntil != null ? Timestamp.valueOf(lockUntil) : null);
            ps.setLong(3, userId);
            ps.executeUpdate();
        }
    }

    public void resetLoginFailures(long userId) throws SQLException {
        String sql = "UPDATE users SET failed_login_attempts = 0, lock_until = NULL WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    public void updatePasswordHash(long userId, String newHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setMobile(rs.getString("mobile"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setStatus(UserStatus.valueOf(rs.getString("status")));
        u.setFailedLoginAttempts(rs.getInt("failed_login_attempts"));
        Timestamp lock = rs.getTimestamp("lock_until");
        u.setLockUntil(lock != null ? lock.toLocalDateTime() : null);
        Timestamp created = rs.getTimestamp("created_at");
        u.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        Timestamp updated = rs.getTimestamp("updated_at");
        u.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        return u;
    }
}
