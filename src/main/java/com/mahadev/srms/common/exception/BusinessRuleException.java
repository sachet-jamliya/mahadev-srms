package com.mahadev.srms.common.exception;

/** Thrown when a request is well-formed but breaks a business rule (e.g. a business customer without a business name). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
