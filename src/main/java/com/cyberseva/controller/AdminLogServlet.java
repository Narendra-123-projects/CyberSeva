package com.cyberseva.controller;

import com.cyberseva.dao.ActivityLogDao;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.RetentionCleanupService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/admin/logs"})
public class AdminLogServlet extends HttpServlet {
    private final ActivityLogDao logDao = new ActivityLogDao();
    private final RetentionCleanupService retentionService = new RetentionCleanupService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        String actionFilter = req.getParameter("actionFilter");
        try {
            req.setAttribute("logs", logDao.findRecent(actionFilter, 150));
            req.setAttribute("actionFilter", actionFilter != null ? actionFilter : "");
        } catch (Exception ex) {
            req.setAttribute("logs", List.of());
            req.setAttribute("errorMessage", "Unable to load activity logs.");
        }
        req.getRequestDispatcher("/WEB-INF/views/admin/logs.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int purged = retentionService.purgeExpiredDocuments(
                SessionUtil.getUserId(req),
                SessionUtil.getUserEmail(req),
                SessionUtil.getClientIp(req),
                SessionUtil.getUserAgent(req)
        );
        SessionUtil.setFlashSuccess(req, "Retention cleanup complete. Purged " + purged + " expired document file(s).");
        resp.sendRedirect(req.getContextPath() + "/admin/logs");
    }
}
