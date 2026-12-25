package com.cyberseva.dao;

import com.cyberseva.model.Notification;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class NotificationDao {

    public void insert(Connection conn, Notification n) throws SQLException {
        String sql = "INSERT INTO notifications (user_id, request_id, title, message, is_read) VALUES (?, ?, ?, ?, FALSE)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, n.getUserId());
            if (n.getRequestId() != null) {
                ps.setLong(2, n.getRequestId());
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setString(3, n.getTitle());
            ps.setString(4, n.getMessage());
            ps.executeUpdate();
        }
    }

    public List<Notification> findByUserId(long userId, int limit) throws SQLException {
        String sql = "SELECT id, user_id, request_id, title, message, is_read, created_at "
                + "FROM notifications WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, Math.max(1, Math.min(limit, 100)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setId(rs.getLong("id"));
                    n.setUserId(rs.getLong("user_id"));
                    long reqId = rs.getLong("request_id");
                    n.setRequestId(rs.wasNull() ? null : reqId);
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("message"));
                    n.setRead(rs.getBoolean("is_read"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    n.setCreatedAt(ts != null ? ts.toLocalDateTime() : null);
                    list.add(n);
                }
            }
        }
        return list;
    }

    public long countUnread(long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    public void markAllRead(long userId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    public void markRead(long notificationId, long userId) throws SQLException {
        // user_id filter prevents IDOR on notification updates
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ? AND user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }
}
