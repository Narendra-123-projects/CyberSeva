package com.cyberseva.filter;

import com.cyberseva.security.CsrfTokenUtil;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.ActivityLogService;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

/**
 * Issues per-session CSRF tokens and validates them on all state-changing HTTP methods.
 * For multipart/form-data requests without an X-CSRF-Token header, validation is deferred
 * to CsrfTokenUtil.requireValidToken(req) inside the @MultipartConfig servlet once parts are parsed.
 */
public class CsrfFilter implements Filter {
    private static final Set<String> STATE_CHANGING_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");
    private final ActivityLogService logService = new ActivityLogService();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String uri = req.getRequestURI();
        if (uri.contains("/assets/")) {
            chain.doFilter(request, response);
            return;
        }

        // Ensure CSRF token exists for forms
        HttpSession session = req.getSession(true);
        String token = CsrfTokenUtil.getOrCreateToken(session);
        req.setAttribute(CsrfTokenUtil.SESSION_ATTR, token);

        String method = req.getMethod().toUpperCase();
        if (STATE_CHANGING_METHODS.contains(method)) {
            String contentType = req.getContentType();
            boolean isMultipart = contentType != null && contentType.toLowerCase().startsWith("multipart/");
            String headerToken = req.getHeader(CsrfTokenUtil.HEADER_NAME);

            if (isMultipart && (headerToken == null || headerToken.isBlank())) {
                // Multipart form fields cannot be read safely before servlet @MultipartConfig parsing
                req.setAttribute(CsrfTokenUtil.DEFERRED_ATTR, Boolean.TRUE);
                chain.doFilter(request, response);
                return;
            }

            if (!CsrfTokenUtil.isValid(req)) {
                logService.log(SessionUtil.getUserId(req), SessionUtil.getUserEmail(req),
                        "CSRF_BLOCKED", "REQUEST", null,
                        SessionUtil.getClientIp(req), SessionUtil.getUserAgent(req),
                        "Blocked " + method + " " + req.getRequestURI());
                req.setAttribute("errorMessage", "Security validation failed (invalid or missing CSRF token). Please refresh and try again.");
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                req.getRequestDispatcher("/WEB-INF/views/error/403.jsp").forward(req, res);
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
