package com.hospital.backend.model;

import java.math.BigDecimal;

/**
 * Summary statistics for Hospital Admin/Staff dashboards.
 */
public class DashboardStats {
    private long totalPatients;
    private long totalDoctors;
    private long totalReceptionists;
    private long totalAppointments;
    private long todayAppointments;
    private BigDecimal totalBillingAmount;
    private long unpaidBillsCount;

    public DashboardStats() {}

    public long getTotalPatients() {
        return totalPatients;
    }

    public void setTotalPatients(long totalPatients) {
        this.totalPatients = totalPatients;
    }

    public long getTotalDoctors() {
        return totalDoctors;
    }

    public void setTotalDoctors(long totalDoctors) {
        this.totalDoctors = totalDoctors;
    }

    public long getTotalReceptionists() {
        return totalReceptionists;
    }

    public void setTotalReceptionists(long totalReceptionists) {
        this.totalReceptionists = totalReceptionists;
    }

    public long getTotalAppointments() {
        return totalAppointments;
    }

    public void setTotalAppointments(long totalAppointments) {
        this.totalAppointments = totalAppointments;
    }

    public long getTodayAppointments() {
        return todayAppointments;
    }

    public void setTodayAppointments(long todayAppointments) {
        this.todayAppointments = todayAppointments;
    }

    public BigDecimal getTotalBillingAmount() {
        return totalBillingAmount;
    }

    public void setTotalBillingAmount(BigDecimal totalBillingAmount) {
        this.totalBillingAmount = totalBillingAmount;
    }

    public long getUnpaidBillsCount() {
        return unpaidBillsCount;
    }

    public void setUnpaidBillsCount(long unpaidBillsCount) {
        this.unpaidBillsCount = unpaidBillsCount;
    }
}
