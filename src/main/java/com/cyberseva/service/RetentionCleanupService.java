package com.cyberseva.service;

import com.cyberseva.dao.UploadedDocumentDao;
import com.cyberseva.model.UploadedDocument;
import com.cyberseva.util.AppConfig;
import com.cyberseva.util.FileUploadUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Deletes physical files for expired documents according to the configured retention policy
 * while retaining audit metadata (`is_deleted = TRUE, deleted_at = NOW()`).
 */
public class RetentionCleanupService {
    private static final Logger LOG = LoggerFactory.getLogger(RetentionCleanupService.class);
    private final UploadedDocumentDao docDao = new UploadedDocumentDao();
    private final ActivityLogService logService = new ActivityLogService();

    public int purgeExpiredDocuments(Long actorUserId, String actorEmail, String ip, String userAgent) {
        int purged = 0;
        Path root = AppConfig.getUploadBaseDir();
        try {
            List<UploadedDocument> expired = docDao.findExpiredActiveDocuments(LocalDateTime.now());
            for (UploadedDocument doc : expired) {
                FileUploadUtil.deleteSafely(root, doc.getStorageRelativePath());
                docDao.markDeleted(doc.getId());
                purged++;
            }
            if (purged > 0 || actorUserId != null) {
                logService.log(actorUserId, actorEmail != null ? actorEmail : "SYSTEM",
                        "RETENTION_PURGE", "UPLOADED_DOCUMENT", null, ip, userAgent,
                        "Purged expired document count=" + purged);
            }
            LOG.info("Retention cleanup purged {} expired document(s).", purged);
            return purged;
        } catch (SQLException ex) {
            LOG.error("Retention cleanup failed", ex);
            return purged;
        }
    }
}
