package com.mahadev.srms.common.exception;

/** Thrown when a unique business value (mobile number, chassis number, ...) is already in use. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
