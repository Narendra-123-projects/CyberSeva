package com.cyberseva.dao;

import com.cyberseva.model.ActivityLog;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogDao {

    public void insert(ActivityLog log) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            insert(conn, log);
        }
    }

    public void insert(Connection conn, ActivityLog log) throws SQLException {
        String sql = "INSERT INTO activity_logs (user_id, actor_email, action, entity_type, entity_id, "
                + "ip_address, user_agent, details) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (log.getUserId() != null) {
                ps.setLong(1, log.getUserId());
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, log.getActorEmail());
            ps.setString(3, log.getAction());
            ps.setString(4, log.getEntityType());
            if (log.getEntityId() != null) {
                ps.setLong(5, log.getEntityId());
            } else {
                ps.setNull(5, Types.BIGINT);
            }
            ps.setString(6, log.getIpAddress());
            ps.setString(7, log.getUserAgent());
            ps.setString(8, log.getDetails());
            ps.executeUpdate();
        }
    }

    public List<ActivityLog> findRecent(String actionFilter, int limit) throws SQLException {
        boolean hasFilter = actionFilter != null && !actionFilter.isBlank();
        String sql = hasFilter
                ? "SELECT id, user_id, actor_email, action, entity_type, entity_id, ip_address, user_agent, details, created_at "
                  + "FROM activity_logs WHERE action = ? ORDER BY created_at DESC LIMIT ?"
                : "SELECT id, user_id, actor_email, action, entity_type, entity_id, ip_address, user_agent, details, created_at "
                  + "FROM activity_logs ORDER BY created_at DESC LIMIT ?";
        List<ActivityLog> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (hasFilter) {
                ps.setString(idx++, actionFilter);
            }
            ps.setInt(idx, Math.max(1, Math.min(limit, 200)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ActivityLog l = new ActivityLog();
                    l.setId(rs.getLong("id"));
                    long uid = rs.getLong("user_id");
                    l.setUserId(rs.wasNull() ? null : uid);
                    l.setActorEmail(rs.getString("actor_email"));
                    l.setAction(rs.getString("action"));
                    l.setEntityType(rs.getString("entity_type"));
                    long eid = rs.getLong("entity_id");
                    l.setEntityId(rs.wasNull() ? null : eid);
                    l.setIpAddress(rs.getString("ip_address"));
                    l.setUserAgent(rs.getString("user_agent"));
                    l.setDetails(rs.getString("details"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    l.setCreatedAt(ts != null ? ts.toLocalDateTime() : null);
                    list.add(l);
                }
            }
        }
        return list;
    }
}
