package com.cyberseva.exception;

/** Thrown when a requested entity does not exist or has expired/been removed. */
public class ResourceNotFoundException extends CyberSevaException {
    public ResourceNotFoundException(String message) {
        super(message, 404);
    }
}
