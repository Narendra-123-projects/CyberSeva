package com.cyberseva.security;

import com.cyberseva.util.AppConfig;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window IP login rate limiter (complements DB-backed per-account lockout).
 * Protects against credential stuffing and brute-force attacks across multiple accounts.
 */
public final class LoginAttemptService {
    private static final long WINDOW_SECONDS = 15 * 60L;
    private static final ConcurrentHashMap<String, Deque<Instant>> IP_ATTEMPTS = new ConcurrentHashMap<>();

    private LoginAttemptService() {
    }

    public static boolean isIpBlocked(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return false;
        }
        Deque<Instant> attempts = IP_ATTEMPTS.get(ipAddress);
        if (attempts == null) {
            return false;
        }
        synchronized (attempts) {
            prune(attempts);
            return attempts.size() >= AppConfig.getIpMaxLoginAttempts();
        }
    }

    public static void recordIpFailure(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return;
        }
        Deque<Instant> attempts = IP_ATTEMPTS.computeIfAbsent(ipAddress, k -> new ArrayDeque<>());
        synchronized (attempts) {
            prune(attempts);
            attempts.addLast(Instant.now());
        }
    }

    public static void clearIp(String ipAddress) {
        if (ipAddress != null) {
            IP_ATTEMPTS.remove(ipAddress);
        }
    }

    public static void resetAll() {
        IP_ATTEMPTS.clear();
    }

    private static void prune(Deque<Instant> attempts) {
        Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);
        while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
            attempts.pollFirst();
        }
    }
}
