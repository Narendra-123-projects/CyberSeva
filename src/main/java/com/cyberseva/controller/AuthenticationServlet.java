package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.model.Role;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Handles login for Customer, Cyber Café Owner, and Admin portals.
 * Uses session regeneration on login to prevent session fixation.
 */
@WebServlet(urlPatterns = {"/login", "/admin-login", "/cafe-login"})
public class AuthenticationServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Role existing = SessionUtil.getUserRole(req);
        if (existing != null) {
            resp.sendRedirect(req.getContextPath() + dashboardPathFor(existing));
            return;
        }
        SessionUtil.moveFlashToRequest(req);
        String portal = resolvePortal(req);
        req.setAttribute("portal", portal);
        req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String portal = resolvePortal(req);
        Role expectedRole = switch (portal) {
            case "admin" -> Role.ADMIN;
            case "cafe" -> Role.CAFE_OWNER;
            default -> Role.CUSTOMER;
        };

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        try {
            AuthService.AuthResult result = authService.authenticate(
                    email, password, expectedRole,
                    SessionUtil.getClientIp(req), SessionUtil.getUserAgent(req));

            // Regenerate session ID and rotate CSRF token after authentication
            SessionUtil.createAuthenticatedSession(
                    req,
                    result.user().getId(),
                    result.user().getEmail(),
                    result.user().getFullName(),
                    result.user().getRole(),
                    result.profileId()
            );

            resp.sendRedirect(req.getContextPath() + dashboardPathFor(result.user().getRole()));
        } catch (CyberSevaException ex) {
            req.setAttribute("portal", portal);
            req.setAttribute("errorMessage", ex.getMessage());
            req.setAttribute("emailValue", email);
            resp.setStatus(ex.getHttpStatus() >= 400 ? ex.getHttpStatus() : 400);
            req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
        }
    }

    private String resolvePortal(HttpServletRequest req) {
        String servletPath = req.getServletPath();
        if ("/admin-login".equals(servletPath)) {
            return "admin";
        }
        if ("/cafe-login".equals(servletPath)) {
            return "cafe";
        }
        String param = req.getParameter("portal");
        if ("admin".equalsIgnoreCase(param)) {
            return "admin";
        }
        if ("cafe".equalsIgnoreCase(param)) {
            return "cafe";
        }
        return "customer";
    }

    private String dashboardPathFor(Role role) {
        return switch (role) {
            case ADMIN -> "/admin/dashboard";
            case CAFE_OWNER -> "/cafe/dashboard";
            case CUSTOMER -> "/customer/dashboard";
        };
    }
}
