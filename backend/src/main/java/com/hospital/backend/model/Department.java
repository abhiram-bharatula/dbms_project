package com.hospital.backend.model;

/**
 * Represents a hospital department entity (DEPARTMENT table in Oracle 11g).
 */
public class Department {
    private Integer deptId;
    private String deptName;
    private String description;
    private Integer doctorCount; // Aggregate metric

    public Department() {}

    public Department(Integer deptId, String deptName, String description) {
        this.deptId = deptId;
        this.deptName = deptName;
        this.description = description;
    }

    public Integer getDeptId() {
        return deptId;
    }

    public void setDeptId(Integer deptId) {
        this.deptId = deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getDoctorCount() {
        return doctorCount;
    }

    public void setDoctorCount(Integer doctorCount) {
        this.doctorCount = doctorCount;
    }
}
