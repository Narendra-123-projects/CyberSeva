package com.cyberseva.security;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Strict server-side allowlist validation helpers.
 */
public final class InputValidator {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{1,190}\\.[A-Za-z]{2,10}$");
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^[6-9][0-9]{9}$");
    private static final Pattern PINCODE_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9_]{2,40}$");
    private static final Pattern SAFE_TEXT_ID = Pattern.compile("^[0-9]{1,18}$");

    private InputValidator() {
    }

    public static String trimOrNull(String s) {
        if (s == null) {
            return null;
        }
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String requireNonBlank(String value, String fieldName, int maxLength) {
        String trimmed = trimOrNull(value);
        if (trimmed == null) {
            throw new com.cyberseva.exception.ValidationException(fieldName + " is required.");
        }
        if (trimmed.length() > maxLength) {
            throw new com.cyberseva.exception.ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String optionalText(String value, String fieldName, int maxLength) {
        String trimmed = trimOrNull(value);
        if (trimmed == null) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw new com.cyberseva.exception.ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static boolean isValidEmail(String email) {
        return email != null && email.length() <= 150 && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static String normalizeEmail(String email) {
        if (!isValidEmail(email)) {
            throw new com.cyberseva.exception.ValidationException("Please provide a valid email address.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String requireMobile(String mobile) {
        String cleaned = trimOrNull(mobile);
        if (cleaned == null || !MOBILE_PATTERN.matcher(cleaned).matches()) {
            throw new com.cyberseva.exception.ValidationException("Mobile number must be a valid 10-digit Indian number.");
        }
        return cleaned;
    }

    public static String requirePincode(String pincode) {
        String cleaned = trimOrNull(pincode);
        if (cleaned == null || !PINCODE_PATTERN.matcher(cleaned).matches()) {
            throw new com.cyberseva.exception.ValidationException("PIN code must be a valid 6-digit code.");
        }
        return cleaned;
    }

    public static String requireCode(String code, String fieldName) {
        String normalized = requireNonBlank(code, fieldName, 40).toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (!CODE_PATTERN.matcher(normalized).matches()) {
            throw new com.cyberseva.exception.ValidationException(fieldName + " may only contain letters, numbers, and underscores.");
        }
        return normalized;
    }

    public static long requirePositiveLong(String raw, String fieldName) {
        String cleaned = trimOrNull(raw);
        if (cleaned == null || !SAFE_TEXT_ID.matcher(cleaned).matches()) {
            throw new com.cyberseva.exception.ValidationException("Invalid " + fieldName + ".");
        }
        long val = Long.parseLong(cleaned);
        if (val <= 0) {
            throw new com.cyberseva.exception.ValidationException("Invalid " + fieldName + ".");
        }
        return val;
    }

    public static int requireIntInRange(String raw, String fieldName, int min, int max) {
        try {
            int val = Integer.parseInt(requireNonBlank(raw, fieldName, 12));
            if (val < min || val > max) {
                throw new com.cyberseva.exception.ValidationException(
                        fieldName + " must be between " + min + " and " + max + ".");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new com.cyberseva.exception.ValidationException("Invalid numeric value for " + fieldName + ".");
        }
    }

    public static BigDecimal requireNonNegativeAmount(String raw, String fieldName) {
        try {
            BigDecimal amount = new BigDecimal(requireNonBlank(raw, fieldName, 16));
            if (amount.compareTo(BigDecimal.ZERO) < 0 || amount.compareTo(new BigDecimal("100000")) > 0) {
                throw new com.cyberseva.exception.ValidationException(fieldName + " must be between 0 and 100000.");
            }
            return amount;
        } catch (NumberFormatException ex) {
            throw new com.cyberseva.exception.ValidationException("Invalid amount for " + fieldName + ".");
        }
    }

    /**
     * Allowlist-validates comma-separated file types (only PDF, JPG, PNG allowed).
     */
    public static String normalizeAllowedTypes(String raw) {
        if (raw == null || raw.isBlank()) {
            return "PDF,JPG,PNG";
        }
        StringBuilder sb = new StringBuilder();
        for (String token : raw.toUpperCase(Locale.ROOT).split(",")) {
            String t = token.trim();
            if (t.equals("JPEG")) {
                t = "JPG";
            }
            if (t.equals("PDF") || t.equals("JPG") || t.equals("PNG")) {
                if (!sb.isEmpty()) {
                    sb.append(',');
                }
                if (sb.indexOf(t) < 0) {
                    sb.append(t);
                }
            }
        }
        if (sb.isEmpty()) {
            throw new com.cyberseva.exception.ValidationException("Allowed types must include at least one of: PDF, JPG, PNG.");
        }
        return sb.toString();
    }

    /**
     * Strips control characters to prevent log injection (CRLF) and HTTP header injection.
     */
    public static String sanitizeForLog(String input) {
        if (input == null) {
            return "";
        }
        return input.replace('\r', '_').replace('\n', '_').replace('\t', ' ');
    }
}
