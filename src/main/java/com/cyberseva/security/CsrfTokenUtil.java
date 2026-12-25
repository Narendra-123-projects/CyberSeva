package com.cyberseva.security;

import com.cyberseva.exception.SecurityViolationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Synchronizer-token pattern CSRF protection using 256-bit SecureRandom tokens
 * and constant-time comparison to prevent timing side-channels.
 */
public final class CsrfTokenUtil {
    public static final String SESSION_ATTR = "csrfToken";
    public static final String PARAM_NAME = "_csrf";
    public static final String HEADER_NAME = "X-CSRF-Token";
    public static final String DEFERRED_ATTR = "cs.csrf.deferToServlet";

    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfTokenUtil() {
    }

    public static String getOrCreateToken(HttpSession session) {
        Object existing = session.getAttribute(SESSION_ATTR);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        String newToken = generateToken();
        session.setAttribute(SESSION_ATTR, newToken);
        return newToken;
    }

    public static String rotateToken(HttpSession session) {
        String newToken = generateToken();
        session.setAttribute(SESSION_ATTR, newToken);
        return newToken;
    }

    public static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object expectedObj = session.getAttribute(SESSION_ATTR);
        if (!(expectedObj instanceof String expected) || expected.isBlank()) {
            return false;
        }
        String provided = request.getHeader(HEADER_NAME);
        if (provided == null || provided.isBlank()) {
            provided = request.getParameter(PARAM_NAME);
        }
        if (provided == null || provided.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.trim().getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Used by multipart-enabled servlets (or any state-changing endpoint) to guarantee
     * CSRF verification after multipart form parts have been parsed.
     */
    public static void requireValidToken(HttpServletRequest request) {
        if (!isValid(request)) {
            throw new SecurityViolationException("Invalid or missing security token (CSRF check failed). Please refresh and try again.");
        }
    }
}
