package com.hospital.backend.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Catches exceptions and returns user-friendly JSON error messages.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", "error",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "status", "error",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, Object>> handleSecurity(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "status", "error",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrity(DataIntegrityViolationException ex) {
        String msg = ex.getMessage();
        String userFriendly = "Database constraint violation.";
        if (msg != null) {
            if (msg.contains("CK_DOC_PHONE") || msg.contains("CK_RECEP_PHONE") || msg.contains("CK_PAT_PHONE")) {
                userFriendly = "Invalid phone number: Phone must be exactly 10 digits without letters.";
            } else if (msg.contains("CK_DOC_EMAIL") || msg.contains("CK_RECEP_EMAIL")) {
                userFriendly = "Invalid email format: Please enter a valid email address.";
            } else if (msg.contains("CK_BILL_AMOUNT")) {
                userFriendly = "Billing amount must be greater than zero.";
            } else if (msg.contains("CK_PAT_GENDER")) {
                userFriendly = "Gender must be Male, Female, or Other.";
            } else if (msg.contains("unique") || msg.contains("UQ_")) {
                userFriendly = "A record with this unique value (such as username) already exists.";
            }
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", "error",
                "message", userFriendly
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneral(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "status", "error",
                "message", "An unexpected error occurred: " + ex.getMessage()
        ));
    }
}
