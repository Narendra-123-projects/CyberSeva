package com.cyberseva.service;

import com.cyberseva.dao.ActivityLogDao;
import com.cyberseva.model.ActivityLog;
import com.cyberseva.security.InputValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;

public class ActivityLogService {
    private static final Logger LOG = LoggerFactory.getLogger(ActivityLogService.class);
    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    public void log(Long userId, String actorEmail, String action, String entityType,
                    Long entityId, String ip, String userAgent, String details) {
        try {
            ActivityLog entry = build(userId, actorEmail, action, entityType, entityId, ip, userAgent, details);
            activityLogDao.insert(entry);
        } catch (Exception ex) {
            LOG.error("Failed to persist activity log for action={}", InputValidator.sanitizeForLog(action), ex);
        }
    }

    public void log(Connection conn, Long userId, String actorEmail, String action, String entityType,
                    Long entityId, String ip, String userAgent, String details) throws SQLException {
        ActivityLog entry = build(userId, actorEmail, action, entityType, entityId, ip, userAgent, details);
        activityLogDao.insert(conn, entry);
    }

    private ActivityLog build(Long userId, String actorEmail, String action, String entityType,
                              Long entityId, String ip, String userAgent, String details) {
        ActivityLog entry = new ActivityLog();
        entry.setUserId(userId);
        entry.setActorEmail(actorEmail);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setIpAddress(ip);
        entry.setUserAgent(userAgent != null && userAgent.length() > 250 ? userAgent.substring(0, 250) : userAgent);
        String safeDetails = InputValidator.sanitizeForLog(details);
        entry.setDetails(safeDetails.length() > 990 ? safeDetails.substring(0, 990) : safeDetails);
        return entry;
    }
}
