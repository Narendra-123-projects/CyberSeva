package com.cyberseva.controller;

import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.ActivityLogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * POST-only logout (CSRF-protected) that invalidates the server-side session.
 */
@WebServlet(urlPatterns = {"/logout"})
public class LogoutServlet extends HttpServlet {
    private final ActivityLogService logService = new ActivityLogService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long userId = SessionUtil.getUserId(req);
        String email = SessionUtil.getUserEmail(req);
        if (userId != null) {
            logService.log(userId, email, "LOGOUT", "USER", userId,
                    SessionUtil.getClientIp(req), SessionUtil.getUserAgent(req), "User logged out");
        }
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SessionUtil.setFlashSuccess(req, "You have been logged out securely.");
        resp.sendRedirect(req.getContextPath() + "/login");
    }
}
