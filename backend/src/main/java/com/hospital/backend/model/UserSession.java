package com.hospital.backend.model;

import java.io.Serializable;

/**
 * Represents an authenticated user's session in the Hospital Management System.
 */
public class UserSession implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long userId;
    private String username;
    private String role; // "admin", "doctor", "receptionist"
    private String fullName;

    public UserSession() {}

    public UserSession(Long userId, String username, String role, String fullName) {
        this.userId = userId;
        this.username = username;
        this.role = role;
        this.fullName = fullName;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }
}
