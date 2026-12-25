package com.cyberseva.service;

import com.cyberseva.dao.NotificationDao;
import com.cyberseva.model.Notification;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class NotificationService {
    private final NotificationDao notificationDao = new NotificationDao();

    public void notify(Connection conn, long userId, Long requestId, String title, String message) throws SQLException {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setRequestId(requestId);
        n.setTitle(title.length() > 150 ? title.substring(0, 150) : title);
        n.setMessage(message.length() > 600 ? message.substring(0, 600) : message);
        notificationDao.insert(conn, n);
    }

    public List<Notification> getForUser(long userId, int limit) throws SQLException {
        return notificationDao.findByUserId(userId, limit);
    }

    public long countUnread(long userId) throws SQLException {
        return notificationDao.countUnread(userId);
    }

    public void markRead(long notificationId, long userId) throws SQLException {
        notificationDao.markRead(notificationId, userId);
    }

    public void markAllRead(long userId) throws SQLException {
        notificationDao.markAllRead(userId);
    }
}
