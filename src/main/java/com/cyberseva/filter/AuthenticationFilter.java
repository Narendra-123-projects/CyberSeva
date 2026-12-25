package com.cyberseva.filter;

import com.cyberseva.security.SessionUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Ensures unauthenticated users cannot access protected routes.
 */
public class AuthenticationFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        if (SessionUtil.getUserId(req) == null || SessionUtil.getUserRole(req) == null) {
            String ctx = req.getContextPath();
            String path = req.getRequestURI().substring(ctx.length());
            String loginTarget = "/login";
            if (path.startsWith("/admin/")) {
                loginTarget = "/login?portal=admin";
            } else if (path.startsWith("/cafe/")) {
                loginTarget = "/login?portal=cafe";
            } else if (path.startsWith("/customer/")) {
                loginTarget = "/login?portal=customer";
            }
            res.sendRedirect(ctx + loginTarget);
            return;
        }
        chain.doFilter(request, response);
    }
}
