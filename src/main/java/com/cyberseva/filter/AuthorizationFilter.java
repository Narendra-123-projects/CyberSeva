package com.cyberseva.filter;

import com.cyberseva.model.Role;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.ActivityLogService;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Server-side Role-Based Access Control (RBAC) filter enforcing strict URL-prefix separation.
 */
public class AuthorizationFilter implements Filter {
    private final ActivityLogService logService = new ActivityLogService();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        Role role = SessionUtil.getUserRole(req);
        String ctx = req.getContextPath();
        String path = req.getRequestURI().substring(ctx.length());

        boolean allowed = false;
        if (path.startsWith("/customer/")) {
            allowed = (role == Role.CUSTOMER);
        } else if (path.startsWith("/admin/")) {
            allowed = (role == Role.ADMIN);
        } else if (path.startsWith("/cafe/")) {
            allowed = (role == Role.CAFE_OWNER);
        } else {
            allowed = true;
        }

        if (!allowed) {
            logService.log(SessionUtil.getUserId(req), SessionUtil.getUserEmail(req),
                    "ACCESS_DENIED", "ROUTE", null,
                    SessionUtil.getClientIp(req), SessionUtil.getUserAgent(req),
                    "Denied " + role + " access to " + path);
            req.setAttribute("errorMessage", "You do not have permission to access this page.");
            res.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.getRequestDispatcher("/WEB-INF/views/error/403.jsp").forward(req, res);
            return;
        }

        chain.doFilter(request, response);
    }
}
