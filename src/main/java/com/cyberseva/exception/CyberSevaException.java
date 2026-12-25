package com.cyberseva.exception;

/**
 * Base runtime exception for domain and application errors in CyberSeva.
 * Keeps user-facing messages safe while preserving internal diagnostic causes for server logs.
 */
public class CyberSevaException extends RuntimeException {
    private final int httpStatus;

    public CyberSevaException(String message) {
        this(message, 400, null);
    }

    public CyberSevaException(String message, int httpStatus) {
        this(message, httpStatus, null);
    }

    public CyberSevaException(String message, int httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
