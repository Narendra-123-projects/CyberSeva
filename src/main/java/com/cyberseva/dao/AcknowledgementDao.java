package com.cyberseva.dao;

import com.cyberseva.model.Acknowledgement;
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

public class AcknowledgementDao {

    public long insert(Connection conn, Acknowledgement ack) throws SQLException {
        String sql = "INSERT INTO acknowledgements (request_id, cafe_id, reference_number, stored_filename, "
                + "original_filename_sanitized, content_type, file_size_bytes, sha256_checksum, "
                + "storage_relative_path, remarks, uploaded_by_user_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, ack.getRequestId());
            ps.setLong(2, ack.getCafeId());
            ps.setString(3, ack.getReferenceNumber());
            ps.setString(4, ack.getStoredFilename());
            ps.setString(5, ack.getOriginalFilenameSanitized());
            ps.setString(6, ack.getContentType());
            ps.setLong(7, ack.getFileSizeBytes());
            ps.setString(8, ack.getSha256Checksum());
            ps.setString(9, ack.getStorageRelativePath());
            ps.setString(10, ack.getRemarks());
            ps.setLong(11, ack.getUploadedByUserId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Creating acknowledgement failed, no ID returned.");
            }
        }
    }

    public Optional<Acknowledgement> findByRequestId(long requestId) throws SQLException {
        String sql = baseSelect() + " WHERE a.request_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Acknowledgement> findById(long id) throws SQLException {
        String sql = baseSelect() + " WHERE a.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<Acknowledgement> findAll() throws SQLException {
        String sql = baseSelect() + " ORDER BY a.uploaded_at DESC";
        List<Acknowledgement> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    private String baseSelect() {
        return "SELECT a.id, a.request_id, sr.request_number, s.name AS service_name, a.cafe_id, cc.cafe_name, "
                + "a.reference_number, a.stored_filename, a.original_filename_sanitized, a.content_type, "
                + "a.file_size_bytes, a.sha256_checksum, a.storage_relative_path, a.remarks, "
                + "a.uploaded_by_user_id, a.uploaded_at, a.is_deleted, a.deleted_at "
                + "FROM acknowledgements a "
                + "JOIN service_requests sr ON a.request_id = sr.id "
                + "JOIN services s ON sr.service_id = s.id "
                + "JOIN cyber_cafes cc ON a.cafe_id = cc.id";
    }

    private Acknowledgement mapRow(ResultSet rs) throws SQLException {
        Acknowledgement a = new Acknowledgement();
        a.setId(rs.getLong("id"));
        a.setRequestId(rs.getLong("request_id"));
        a.setRequestNumber(rs.getString("request_number"));
        a.setServiceName(rs.getString("service_name"));
        a.setCafeId(rs.getLong("cafe_id"));
        a.setCafeName(rs.getString("cafe_name"));
        a.setReferenceNumber(rs.getString("reference_number"));
        a.setStoredFilename(rs.getString("stored_filename"));
        a.setOriginalFilenameSanitized(rs.getString("original_filename_sanitized"));
        a.setContentType(rs.getString("content_type"));
        a.setFileSizeBytes(rs.getLong("file_size_bytes"));
        a.setSha256Checksum(rs.getString("sha256_checksum"));
        a.setStorageRelativePath(rs.getString("storage_relative_path"));
        a.setRemarks(rs.getString("remarks"));
        a.setUploadedByUserId(rs.getLong("uploaded_by_user_id"));
        Timestamp up = rs.getTimestamp("uploaded_at");
        a.setUploadedAt(up != null ? up.toLocalDateTime() : null);
        a.setDeleted(rs.getBoolean("is_deleted"));
        Timestamp del = rs.getTimestamp("deleted_at");
        a.setDeletedAt(del != null ? del.toLocalDateTime() : null);
        return a;
    }
}
