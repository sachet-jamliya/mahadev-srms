package com.mahadev.srms.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Converts exceptions into RFC 9457 problem responses so every error has the same JSON shape.
 * Extending {@link ResponseEntityExceptionHandler} also covers Spring MVC's own errors
 * (bad JSON, wrong parameter types, upload too large, ...).
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        log.warn("Not found: {}", masked(ex.getMessage()));
        return problem(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage());
    }

    @ExceptionHandler(DuplicateResourceException.class)
    ProblemDetail handleDuplicate(DuplicateResourceException ex) {
        log.warn("Duplicate: {}", masked(ex.getMessage()));
        return problem(HttpStatus.CONFLICT, "Duplicate resource", ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    ProblemDetail handleBusinessRule(BusinessRuleException ex) {
        log.warn("Refused: {}", masked(ex.getMessage()));
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Business rule violated", ex.getMessage());
    }

    /** Failed logins. The message never says whether the username exists. */
    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail handleAuthentication(AuthenticationException ex) {
        String detail = switch (ex) {
            case LockedException locked -> "Too many wrong passwords. This account is locked for 15 minutes.";
            case DisabledException disabled -> "This account is disabled.";
            case BadCredentialsException bad -> "Wrong username or password.";
            default -> "Login failed.";
        };
        return problem(HttpStatus.UNAUTHORIZED, "Login failed", detail);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        // Field names and messages only, never the values typed in.
        log.warn("Validation failed: {}", errors);
        ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "Validation failed", "One or more fields are invalid");
        detail.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(detail);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        // The database message would contain the duplicate value (e.g. a mobile number), so it is not logged.
        log.warn("Data conflict: a unique value is already in use");
        return problem(HttpStatus.CONFLICT, "Data conflict",
                "The request conflicts with existing data (a unique value may already be in use)");
    }

    /** Hides the middle of 10-digit mobile numbers in log lines (9876543210 -> 98******10); the response is unchanged. */
    static String masked(String message) {
        return message == null ? null : message.replaceAll("(?<!\\d)(\\d{2})\\d{6}(\\d{2})(?!\\d)", "$1******$2");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
