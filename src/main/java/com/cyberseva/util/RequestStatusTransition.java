package com.cyberseva.util;

import com.cyberseva.exception.SecurityViolationException;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.Role;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Strict server-side state machine for service request status transitions,
 * enforcing which transitions are permitted per role.
 */
public final class RequestStatusTransition {
    private static final Map<RequestStatus, Set<RequestStatus>> ADMIN_TRANSITIONS = new EnumMap<>(RequestStatus.class);
    private static final Map<RequestStatus, Set<RequestStatus>> CAFE_TRANSITIONS = new EnumMap<>(RequestStatus.class);

    static {
        ADMIN_TRANSITIONS.put(RequestStatus.PENDING, EnumSet.of(RequestStatus.UNDER_REVIEW, RequestStatus.APPROVED, RequestStatus.ASSIGNED, RequestStatus.REJECTED));
        ADMIN_TRANSITIONS.put(RequestStatus.UNDER_REVIEW, EnumSet.of(RequestStatus.APPROVED, RequestStatus.ASSIGNED, RequestStatus.REJECTED));
        ADMIN_TRANSITIONS.put(RequestStatus.APPROVED, EnumSet.of(RequestStatus.ASSIGNED, RequestStatus.REJECTED));
        ADMIN_TRANSITIONS.put(RequestStatus.ASSIGNED, EnumSet.of(RequestStatus.ASSIGNED, RequestStatus.REJECTED));
        ADMIN_TRANSITIONS.put(RequestStatus.IN_PROGRESS, EnumSet.of(RequestStatus.REJECTED));
        ADMIN_TRANSITIONS.put(RequestStatus.COMPLETED, EnumSet.noneOf(RequestStatus.class));
        ADMIN_TRANSITIONS.put(RequestStatus.REJECTED, EnumSet.noneOf(RequestStatus.class));

        CAFE_TRANSITIONS.put(RequestStatus.ASSIGNED, EnumSet.of(RequestStatus.IN_PROGRESS));
        CAFE_TRANSITIONS.put(RequestStatus.IN_PROGRESS, EnumSet.of(RequestStatus.COMPLETED, RequestStatus.REJECTED));
        CAFE_TRANSITIONS.put(RequestStatus.COMPLETED, EnumSet.noneOf(RequestStatus.class));
        CAFE_TRANSITIONS.put(RequestStatus.REJECTED, EnumSet.noneOf(RequestStatus.class));
    }

    private RequestStatusTransition() {
    }

    public static boolean isAllowed(Role role, RequestStatus from, RequestStatus to) {
        if (role == null || from == null || to == null) {
            return false;
        }
        Set<RequestStatus> allowed = switch (role) {
            case ADMIN -> ADMIN_TRANSITIONS.getOrDefault(from, EnumSet.noneOf(RequestStatus.class));
            case CAFE_OWNER -> CAFE_TRANSITIONS.getOrDefault(from, EnumSet.noneOf(RequestStatus.class));
            case CUSTOMER -> EnumSet.noneOf(RequestStatus.class);
        };
        return allowed.contains(to);
    }

    public static void requireAllowed(Role role, RequestStatus from, RequestStatus to) {
        if (!isAllowed(role, from, to)) {
            throw new SecurityViolationException("Invalid status transition from " + from + " to " + to
                    + " for role " + role + ".");
        }
    }
}
