package com.cyberseva.controller;

import com.cyberseva.security.InputValidator;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.NotificationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/notifications"})
public class NotificationServlet extends HttpServlet {
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        long userId = SessionUtil.getUserId(req);
        try {
            req.setAttribute("notifications", notificationService.getForUser(userId, 50));
            req.setAttribute("unreadCount", notificationService.countUnread(userId));
        } catch (Exception ex) {
            req.setAttribute("notifications", List.of());
            req.setAttribute("errorMessage", "Failed to load notifications.");
        }
        req.getRequestDispatcher("/WEB-INF/views/common/notifications.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long userId = SessionUtil.getUserId(req);
        String action = req.getParameter("action");
        try {
            if ("readAll".equals(action)) {
                notificationService.markAllRead(userId);
            } else {
                long id = InputValidator.requirePositiveLong(req.getParameter("id"), "notification ID");
                notificationService.markRead(id, userId);
            }
        } catch (Exception ignored) {
            // Silently ignore invalid notification IDs
        }
        resp.sendRedirect(req.getContextPath() + "/notifications");
    }
}
