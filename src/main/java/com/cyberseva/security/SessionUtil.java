package com.cyberseva.security;

import com.cyberseva.model.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Safe session attribute helpers to centralize authentication state and prevent fixation.
 */
public final class SessionUtil {
    public static final String ATTR_USER_ID = "authUserId";
    public static final String ATTR_USER_EMAIL = "authUserEmail";
    public static final String ATTR_USER_NAME = "authUserName";
    public static final String ATTR_USER_ROLE = "authUserRole";
    public static final String ATTR_CUSTOMER_ID = "authCustomerId";
    public static final String ATTR_ADMIN_ID = "authAdminId";
    public static final String ATTR_CAFE_ID = "authCafeId";

    public static final String FLASH_SUCCESS = "flashSuccess";
    public static final String FLASH_ERROR = "flashError";

    private SessionUtil() {
    }

    /**
     * Prevents session fixation by invalidating any prior session and issuing a fresh session ID,
     * plus rotating the CSRF token.
     */
    public static HttpSession createAuthenticatedSession(HttpServletRequest request,
                                                         long userId,
                                                         String email,
                                                         String fullName,
                                                         Role role,
                                                         Long profileId) {
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession newSession = request.getSession(true);
        newSession.setMaxInactiveInterval(20 * 60);
        newSession.setAttribute(ATTR_USER_ID, userId);
        newSession.setAttribute(ATTR_USER_EMAIL, email);
        newSession.setAttribute(ATTR_USER_NAME, fullName);
        newSession.setAttribute(ATTR_USER_ROLE, role.name());
        if (role == Role.CUSTOMER && profileId != null) {
            newSession.setAttribute(ATTR_CUSTOMER_ID, profileId);
        } else if (role == Role.ADMIN && profileId != null) {
            newSession.setAttribute(ATTR_ADMIN_ID, profileId);
        } else if (role == Role.CAFE_OWNER && profileId != null) {
            newSession.setAttribute(ATTR_CAFE_ID, profileId);
        }
        CsrfTokenUtil.rotateToken(newSession);
        return newSession;
    }

    public static Long getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object val = session.getAttribute(ATTR_USER_ID);
        return (val instanceof Long id) ? id : null;
    }

    public static Role getUserRole(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object val = session.getAttribute(ATTR_USER_ROLE);
        if (val instanceof String name) {
            try {
                return Role.valueOf(name);
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
        return null;
    }

    public static String getUserEmail(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(ATTR_USER_EMAIL) instanceof String s ? s : null;
    }

    public static Long getCustomerId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(ATTR_CUSTOMER_ID) instanceof Long id ? id : null;
    }

    public static Long getAdminId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(ATTR_ADMIN_ID) instanceof Long id ? id : null;
    }

    public static Long getCafeId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(ATTR_CAFE_ID) instanceof Long id ? id : null;
    }

    public static String getClientIp(HttpServletRequest request) {
        // Use remoteAddr directly so untrusted X-Forwarded-For headers cannot spoof rate-limiting/audit logs.
        return request.getRemoteAddr();
    }

    public static String getUserAgent(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        if (ua == null) {
            return "";
        }
        ua = InputValidator.sanitizeForLog(ua);
        return ua.length() > 250 ? ua.substring(0, 250) : ua;
    }

    public static void setFlashSuccess(HttpServletRequest request, String message) {
        request.getSession(true).setAttribute(FLASH_SUCCESS, message);
    }

    public static void setFlashError(HttpServletRequest request, String message) {
        request.getSession(true).setAttribute(FLASH_ERROR, message);
    }

    public static void moveFlashToRequest(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        Object ok = session.getAttribute(FLASH_SUCCESS);
        if (ok != null) {
            request.setAttribute(FLASH_SUCCESS, ok);
            session.removeAttribute(FLASH_SUCCESS);
        }
        Object err = session.getAttribute(FLASH_ERROR);
        if (err != null) {
            request.setAttribute(FLASH_ERROR, err);
            session.removeAttribute(FLASH_ERROR);
        }
    }
}
