package com.hospital.backend.dao;

import com.hospital.backend.model.DashboardStats;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

/**
 * Data Access Object for real-time aggregate hospital metrics.
 */
@Repository
public class StatsDao {

    private final JdbcClient jdbcClient;

    public StatsDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public DashboardStats getOverallStats() {
        DashboardStats stats = new DashboardStats();

        Long patients = jdbcClient.sql("SELECT COUNT(*) FROM PATIENT").query(Long.class).single();
        stats.setTotalPatients(patients != null ? patients : 0);

        Long doctors = jdbcClient.sql("SELECT COUNT(*) FROM DOCTOR").query(Long.class).single();
        stats.setTotalDoctors(doctors != null ? doctors : 0);

        Long receptionists = jdbcClient.sql("SELECT COUNT(*) FROM RECEPTIONIST").query(Long.class).single();
        stats.setTotalReceptionists(receptionists != null ? receptionists : 0);

        Long appts = jdbcClient.sql("SELECT COUNT(*) FROM APPOINTMENT").query(Long.class).single();
        stats.setTotalAppointments(appts != null ? appts : 0);

        Long todayAppts = jdbcClient.sql("SELECT COUNT(*) FROM APPOINTMENT WHERE TRUNC(appt_date) = TRUNC(SYSDATE)")
                .query(Long.class).single();
        stats.setTodayAppointments(todayAppts != null ? todayAppts : 0);

        BigDecimal totalBilling = jdbcClient.sql("SELECT NVL(SUM(amount), 0) FROM BILL")
                .query(BigDecimal.class).single();
        stats.setTotalBillingAmount(totalBilling != null ? totalBilling : BigDecimal.ZERO);

        Long unpaid = jdbcClient.sql("SELECT COUNT(*) FROM BILL WHERE status = 'UNPAID'")
                .query(Long.class).single();
        stats.setUnpaidBillsCount(unpaid != null ? unpaid : 0);

        return stats;
    }

    public long getDoctorTodayAppointments(Long doctorId) {
        Long count = jdbcClient.sql("SELECT COUNT(*) FROM APPOINTMENT WHERE doctor_id = :id AND TRUNC(appt_date) = TRUNC(SYSDATE)")
                .param("id", doctorId)
                .query(Long.class)
                .single();
        return count != null ? count : 0;
    }

    public long getDoctorUpcomingAppointments(Long doctorId) {
        Long count = jdbcClient.sql("SELECT COUNT(*) FROM APPOINTMENT WHERE doctor_id = :id AND TRUNC(appt_date) >= TRUNC(SYSDATE) AND status = 'BOOKED'")
                .param("id", doctorId)
                .query(Long.class)
                .single();
        return count != null ? count : 0;
    }

    public long getDoctorCompletedAppointments(Long doctorId) {
        Long count = jdbcClient.sql("SELECT COUNT(*) FROM APPOINTMENT WHERE doctor_id = :id AND status = 'COMPLETED'")
                .param("id", doctorId)
                .query(Long.class)
                .single();
        return count != null ? count : 0;
    }
}
