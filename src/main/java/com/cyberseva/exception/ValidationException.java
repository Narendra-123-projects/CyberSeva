package com.cyberseva.exception;

/** Thrown when input validation or business rules fail. */
public class ValidationException extends CyberSevaException {
    public ValidationException(String message) {
        super(message, 400);
    }
}
