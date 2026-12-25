package com.cyberseva.exception;

/** Thrown when an authenticated user lacks permission or tries to access another user's resource (IDOR). */
public class UnauthorizedException extends CyberSevaException {
    public UnauthorizedException(String message) {
        super(message, 403);
    }
}
