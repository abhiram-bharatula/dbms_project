package com.hospital.backend.model;

/**
 * Represents a receptionist entity (RECEPTIONIST table in Oracle 11g).
 */
public class Receptionist {
    private Long recepId;
    private String fullName;
    private String username;
    private String password;
    private String phone;
    private String email;

    public Receptionist() {}

    public Long getRecepId() {
        return recepId;
    }

    public void setRecepId(Long recepId) {
        this.recepId = recepId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
