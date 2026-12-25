package com.cyberseva.dao;

import com.cyberseva.model.UploadedDocument;
import com.cyberseva.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UploadedDocumentDao {

    public long insert(Connection conn, UploadedDocument doc) throws SQLException {
        String sql = "INSERT INTO uploaded_documents (request_id, required_document_id, uploaded_by_user_id, "
                + "stored_filename, original_filename_sanitized, content_type, file_size_bytes, "
                + "sha256_checksum, storage_relative_path, access_expires_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, doc.getRequestId());
            if (doc.getRequiredDocumentId() != null) {
                ps.setLong(2, doc.getRequiredDocumentId());
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setLong(3, doc.getUploadedByUserId());
            ps.setString(4, doc.getStoredFilename());
            ps.setString(5, doc.getOriginalFilenameSanitized());
            ps.setString(6, doc.getContentType());
            ps.setLong(7, doc.getFileSizeBytes());
            ps.setString(8, doc.getSha256Checksum());
            ps.setString(9, doc.getStorageRelativePath());
            ps.setTimestamp(10, Timestamp.valueOf(doc.getAccessExpiresAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Creating uploaded document record failed, no ID returned.");
            }
        }
    }

    public Optional<UploadedDocument> findById(long id) throws SQLException {
        String sql = baseSelect() + " WHERE ud.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<UploadedDocument> findByRequestId(long requestId) throws SQLException {
        String sql = baseSelect() + " WHERE ud.request_id = ? ORDER BY ud.uploaded_at ASC";
        List<UploadedDocument> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<UploadedDocument> findExpiredActiveDocuments(LocalDateTime now) throws SQLException {
        String sql = baseSelect() + " WHERE ud.is_deleted = FALSE AND ud.access_expires_at <= ?";
        List<UploadedDocument> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(now));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public void shortenAccessExpiryForRequest(Connection conn, long requestId, LocalDateTime expiresAt) throws SQLException {
        String sql = "UPDATE uploaded_documents SET access_expires_at = ? WHERE request_id = ? AND is_deleted = FALSE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(expiresAt));
            ps.setLong(2, requestId);
            ps.executeUpdate();
        }
    }

    public void markDeleted(long id) throws SQLException {
        String sql = "UPDATE uploaded_documents SET is_deleted = TRUE, deleted_at = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private String baseSelect() {
        return "SELECT ud.id, ud.request_id, ud.required_document_id, srd.document_name AS required_doc_name, "
                + "ud.uploaded_by_user_id, ud.stored_filename, ud.original_filename_sanitized, ud.content_type, "
                + "ud.file_size_bytes, ud.sha256_checksum, ud.storage_relative_path, ud.access_expires_at, "
                + "ud.is_deleted, ud.deleted_at, ud.uploaded_at "
                + "FROM uploaded_documents ud "
                + "LEFT JOIN service_required_documents srd ON ud.required_document_id = srd.id";
    }

    private UploadedDocument mapRow(ResultSet rs) throws SQLException {
        UploadedDocument d = new UploadedDocument();
        d.setId(rs.getLong("id"));
        d.setRequestId(rs.getLong("request_id"));
        long reqDocId = rs.getLong("required_document_id");
        d.setRequiredDocumentId(rs.wasNull() ? null : reqDocId);
        d.setRequiredDocumentName(rs.getString("required_doc_name"));
        d.setUploadedByUserId(rs.getLong("uploaded_by_user_id"));
        d.setStoredFilename(rs.getString("stored_filename"));
        d.setOriginalFilenameSanitized(rs.getString("original_filename_sanitized"));
        d.setContentType(rs.getString("content_type"));
        d.setFileSizeBytes(rs.getLong("file_size_bytes"));
        d.setSha256Checksum(rs.getString("sha256_checksum"));
        d.setStorageRelativePath(rs.getString("storage_relative_path"));
        Timestamp exp = rs.getTimestamp("access_expires_at");
        d.setAccessExpiresAt(exp != null ? exp.toLocalDateTime() : null);
        d.setDeleted(rs.getBoolean("is_deleted"));
        Timestamp del = rs.getTimestamp("deleted_at");
        d.setDeletedAt(del != null ? del.toLocalDateTime() : null);
        Timestamp up = rs.getTimestamp("uploaded_at");
        d.setUploadedAt(up != null ? up.toLocalDateTime() : null);
        return d;
    }
}
