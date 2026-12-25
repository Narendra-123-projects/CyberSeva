package com.cyberseva.exception;

/** Thrown when a security violation (path traversal, spoofed file signature, CSRF, invalid transition) is detected. */
public class SecurityViolationException extends CyberSevaException {
    public SecurityViolationException(String message) {
        super(message, 403);
    }
}
