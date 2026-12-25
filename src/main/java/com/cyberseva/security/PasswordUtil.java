package com.cyberseva.security;

import com.cyberseva.util.AppConfig;
import org.mindrot.jbcrypt.BCrypt;

/**
 * BCrypt password hashing and constant-time verification helper.
 * Passwords are never logged or stored in plain text.
 */
public final class PasswordUtil {
    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 72; // BCrypt input limit

    private PasswordUtil() {
    }

    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException("Password must not be empty.");
        }
        if (plainPassword.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Password exceeds maximum length of 72 characters.");
        }
        String salt = BCrypt.gensalt(AppConfig.getBcryptCost());
        return BCrypt.hashpw(plainPassword, salt);
    }

    public static boolean verifyPassword(String plainPassword, String storedHash) {
        if (plainPassword == null || plainPassword.isEmpty() || storedHash == null || storedHash.isEmpty()) {
            return false;
        }
        if (plainPassword.length() > MAX_LENGTH) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, storedHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Enforces reasonable password strength:
     * 8-72 chars, at least 1 uppercase, 1 lowercase, 1 digit, and 1 special character.
     */
    public static boolean isStrongPassword(String password) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            return false;
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (!Character.isWhitespace(c)) {
                hasSpecial = true;
            }
        }
        return hasUpper && hasLower && hasDigit && hasSpecial;
    }
}
