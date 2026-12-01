package com.hospital.backend.util;

import java.util.regex.Pattern;

/**
 * Validates entity attributes before database operations to uphold data integrity
 * and match Oracle 11g CHECK constraints.
 */
public class ValidationHelper {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public static void validateFullName(String name) {
        if (name == null || name.trim().length() < 2) {
            throw new IllegalArgumentException("Full name is required and must be at least 2 characters.");
        }
    }

    public static void validateUsername(String username) {
        if (username == null || username.trim().length() < 3) {
            throw new IllegalArgumentException("Username is required and must be at least 3 characters.");
        }
    }

    public static void validatePhone(String phone) {
        if (phone != null && !phone.isBlank()) {
            if (!PHONE_PATTERN.matcher(phone.trim()).matches()) {
                throw new IllegalArgumentException("Phone number must be exactly 10 numeric digits (e.g., 9876543210). Cannot contain letters or symbols.");
            }
        }
    }

    public static void validateEmail(String email) {
        if (email != null && !email.isBlank()) {
            if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
                throw new IllegalArgumentException("Invalid email format (e.g., name@example.com).");
            }
        }
    }
}
