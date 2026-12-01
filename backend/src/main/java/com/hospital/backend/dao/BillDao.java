package com.hospital.backend.dao;

import com.hospital.backend.model.Bill;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for BILL table in Oracle 11g.
 */
@Repository
public class BillDao {

    private final JdbcClient jdbcClient;

    public BillDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Bill> findAll(String status, LocalDate date) {
        return findAll(status, date, null);
    }

    public List<Bill> findAll(String status, LocalDate date, String search) {
        StringBuilder sql = new StringBuilder("""
            SELECT b.bill_id, b.patient_id, p.full_name AS patient_name, p.phone AS patient_phone,
                   b.appt_id, d.full_name AS doctor_name, b.amount, b.bill_date, b.status
            FROM BILL b
            JOIN PATIENT p ON b.patient_id = p.patient_id
            LEFT JOIN APPOINTMENT a ON b.appt_id = a.appt_id
            LEFT JOIN DOCTOR d ON a.doctor_id = d.doctor_id
            WHERE 1=1
        """);

        if (status != null && !status.isBlank()) {
            sql.append(" AND b.status = :status");
        }
        if (date != null) {
            sql.append(" AND TRUNC(b.bill_date) = TRUNC(:date)");
        }
        if (search != null && !search.isBlank()) {
            sql.append("""
                 AND (TO_CHAR(b.bill_id) LIKE :search
                      OR LOWER(p.full_name) LIKE :search
                      OR p.phone LIKE :search
                      OR (d.full_name IS NOT NULL AND LOWER(d.full_name) LIKE :search))
            """);
        }
        sql.append(" ORDER BY b.bill_date DESC, b.bill_id DESC");

        var query = jdbcClient.sql(sql.toString());
        if (status != null && !status.isBlank()) {
            query = query.param("status", status.toUpperCase());
        }
        if (date != null) {
            query = query.param("date", Date.valueOf(date));
        }
        if (search != null && !search.isBlank()) {
            query = query.param("search", "%" + search.trim().toLowerCase() + "%");
        }

        return query.query((rs, rowNum) -> mapRow(rs)).list();
    }

    public Optional<Bill> findById(Long id) {
        String sql = """
            SELECT b.bill_id, b.patient_id, p.full_name AS patient_name, p.phone AS patient_phone,
                   b.appt_id, d.full_name AS doctor_name, b.amount, b.bill_date, b.status
            FROM BILL b
            JOIN PATIENT p ON b.patient_id = p.patient_id
            LEFT JOIN APPOINTMENT a ON b.appt_id = a.appt_id
            LEFT JOIN DOCTOR d ON a.doctor_id = d.doctor_id
            WHERE b.bill_id = :id
        """;
        return jdbcClient.sql(sql)
                .param("id", id)
                .query((rs, rowNum) -> mapRow(rs))
                .optional();
    }

    public Bill create(Bill b) {
        Long nextId = jdbcClient.sql("SELECT seq_bill.NEXTVAL FROM DUAL")
                .query(Long.class)
                .single();

        String status = b.getStatus() != null ? b.getStatus().toUpperCase() : "UNPAID";

        String sql = """
            INSERT INTO BILL (bill_id, patient_id, appt_id, amount, bill_date, status)
            VALUES (:id, :patientId, :apptId, :amount, SYSDATE, :status)
        """;

        jdbcClient.sql(sql)
                .param("id", nextId)
                .param("patientId", b.getPatientId())
                .param("apptId", b.getApptId())
                .param("amount", b.getAmount())
                .param("status", status)
                .update();

        b.setBillId(nextId);
        b.setStatus(status);
        b.setBillDate(LocalDate.now());
        return b;
    }

    public void updateStatus(Long id, String status) {
        String sql = "UPDATE BILL SET status = :status WHERE bill_id = :id";
        jdbcClient.sql(sql)
                .param("status", status.toUpperCase())
                .param("id", id)
                .update();
    }

    private Bill mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        Bill b = new Bill();
        b.setBillId(rs.getLong("bill_id"));
        b.setPatientId(rs.getLong("patient_id"));
        b.setPatientName(rs.getString("patient_name"));
        b.setPatientPhone(rs.getString("patient_phone"));
        long apptId = rs.getLong("appt_id");
        if (!rs.wasNull()) {
            b.setApptId(apptId);
        }
        b.setDoctorName(rs.getString("doctor_name"));
        b.setAmount(rs.getBigDecimal("amount"));
        Date d = rs.getDate("bill_date");
        if (d != null) {
            b.setBillDate(d.toLocalDate());
        }
        b.setStatus(rs.getString("status"));
        return b;
    }
}
