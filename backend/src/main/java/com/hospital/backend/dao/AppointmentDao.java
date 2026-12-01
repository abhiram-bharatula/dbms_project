package com.hospital.backend.dao;

import com.hospital.backend.model.Appointment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for APPOINTMENT table in Oracle 11g.
 */
@Repository
public class AppointmentDao {

    private final JdbcClient jdbcClient;

    public AppointmentDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Appointment> findAll(LocalDate date, Long doctorId, String status) {
        return findAll(date, doctorId, status, null);
    }

    public List<Appointment> findAll(LocalDate date, Long doctorId, String status, String search) {
        StringBuilder sql = new StringBuilder("""
            SELECT a.appt_id, a.patient_id, p.full_name AS patient_name, p.phone AS patient_phone,
                   a.doctor_id, d.full_name AS doctor_name, dept.dept_name,
                   a.appt_date, a.appt_time, a.status, a.created_by
            FROM APPOINTMENT a
            JOIN PATIENT p ON a.patient_id = p.patient_id
            JOIN DOCTOR d ON a.doctor_id = d.doctor_id
            JOIN DEPARTMENT dept ON d.dept_id = dept.dept_id
            WHERE 1=1
        """);

        if (date != null) {
            sql.append(" AND TRUNC(a.appt_date) = TRUNC(:date)");
        }
        if (doctorId != null) {
            sql.append(" AND a.doctor_id = :doctorId");
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND a.status = :status");
        }
        if (search != null && !search.isBlank()) {
            sql.append("""
                 AND (TO_CHAR(a.appt_id) LIKE :search
                      OR LOWER(p.full_name) LIKE :search
                      OR LOWER(d.full_name) LIKE :search
                      OR p.phone LIKE :search)
            """);
        }

        sql.append(" ORDER BY a.appt_date DESC, a.appt_time ASC");

        var query = jdbcClient.sql(sql.toString());
        if (date != null) {
            query = query.param("date", Date.valueOf(date));
        }
        if (doctorId != null) {
            query = query.param("doctorId", doctorId);
        }
        if (status != null && !status.isBlank()) {
            query = query.param("status", status.toUpperCase());
        }
        if (search != null && !search.isBlank()) {
            query = query.param("search", "%" + search.trim().toLowerCase() + "%");
        }

        return query.query((rs, rowNum) -> mapRow(rs)).list();
    }

    public List<Appointment> findForDoctor(Long doctorId, LocalDate date, String status, boolean upcomingOnly) {
        StringBuilder sql = new StringBuilder("""
            SELECT a.appt_id, a.patient_id, p.full_name AS patient_name, p.phone AS patient_phone,
                   a.doctor_id, d.full_name AS doctor_name, dept.dept_name,
                   a.appt_date, a.appt_time, a.status, a.created_by
            FROM APPOINTMENT a
            JOIN PATIENT p ON a.patient_id = p.patient_id
            JOIN DOCTOR d ON a.doctor_id = d.doctor_id
            JOIN DEPARTMENT dept ON d.dept_id = dept.dept_id
            WHERE a.doctor_id = :doctorId
        """);

        if (upcomingOnly) {
            sql.append(" AND TRUNC(a.appt_date) >= TRUNC(SYSDATE)");
        } else if (date != null) {
            sql.append(" AND TRUNC(a.appt_date) = TRUNC(:date)");
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND a.status = :status");
        }

        sql.append(" ORDER BY a.appt_date ASC, a.appt_time ASC");

        var query = jdbcClient.sql(sql.toString()).param("doctorId", doctorId);
        if (!upcomingOnly && date != null) {
            query = query.param("date", Date.valueOf(date));
        }
        if (status != null && !status.isBlank()) {
            query = query.param("status", status.toUpperCase());
        }

        return query.query((rs, rowNum) -> mapRow(rs)).list();
    }

    public Optional<Appointment> findById(Long id) {
        String sql = """
            SELECT a.appt_id, a.patient_id, p.full_name AS patient_name, p.phone AS patient_phone,
                   a.doctor_id, d.full_name AS doctor_name, dept.dept_name,
                   a.appt_date, a.appt_time, a.status, a.created_by
            FROM APPOINTMENT a
            JOIN PATIENT p ON a.patient_id = p.patient_id
            JOIN DOCTOR d ON a.doctor_id = d.doctor_id
            JOIN DEPARTMENT dept ON d.dept_id = dept.dept_id
            WHERE a.appt_id = :id
        """;
        return jdbcClient.sql(sql)
                .param("id", id)
                .query((rs, rowNum) -> mapRow(rs))
                .optional();
    }

    /**
     * Checks if doctor already has an active appointment at the requested date & time slot.
     */
    public boolean hasConflict(Long doctorId, LocalDate apptDate, String apptTime, Long excludeApptId) {
        StringBuilder sql = new StringBuilder("""
            SELECT COUNT(*) FROM APPOINTMENT
            WHERE doctor_id = :doctorId
              AND TRUNC(appt_date) = TRUNC(:apptDate)
              AND appt_time = :apptTime
              AND status <> 'CANCELLED'
        """);

        if (excludeApptId != null) {
            sql.append(" AND appt_id <> :excludeId");
        }

        var query = jdbcClient.sql(sql.toString())
                .param("doctorId", doctorId)
                .param("apptDate", Date.valueOf(apptDate))
                .param("apptTime", apptTime);

        if (excludeApptId != null) {
            query = query.param("excludeId", excludeApptId);
        }

        Integer count = query.query(Integer.class).single();
        return count != null && count > 0;
    }

    public Appointment create(Appointment appt) {
        Long nextId = jdbcClient.sql("SELECT seq_appointment.NEXTVAL FROM DUAL")
                .query(Long.class)
                .single();

        String sql = """
            INSERT INTO APPOINTMENT (appt_id, patient_id, doctor_id, appt_date, appt_time, status, created_by)
            VALUES (:id, :patientId, :doctorId, :apptDate, :apptTime, :status, :createdBy)
        """;

        String status = appt.getStatus() != null ? appt.getStatus().toUpperCase() : "BOOKED";
        String createdBy = appt.getCreatedBy() != null ? appt.getCreatedBy() : "RECEPTIONIST";

        jdbcClient.sql(sql)
                .param("id", nextId)
                .param("patientId", appt.getPatientId())
                .param("doctorId", appt.getDoctorId())
                .param("apptDate", Date.valueOf(appt.getApptDate()))
                .param("apptTime", appt.getApptTime())
                .param("status", status)
                .param("createdBy", createdBy)
                .update();

        appt.setApptId(nextId);
        appt.setStatus(status);
        appt.setCreatedBy(createdBy);
        return appt;
    }

    public void updateStatus(Long id, String status) {
        String sql = "UPDATE APPOINTMENT SET status = :status WHERE appt_id = :id";
        jdbcClient.sql(sql)
                .param("status", status.toUpperCase())
                .param("id", id)
                .update();
    }

    public void reschedule(Long id, LocalDate newDate, String newTime) {
        String sql = "UPDATE APPOINTMENT SET appt_date = :newDate, appt_time = :newTime WHERE appt_id = :id";
        jdbcClient.sql(sql)
                .param("newDate", Date.valueOf(newDate))
                .param("newTime", newTime)
                .param("id", id)
                .update();
    }

    private Appointment mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        Appointment a = new Appointment();
        a.setApptId(rs.getLong("appt_id"));
        a.setPatientId(rs.getLong("patient_id"));
        a.setPatientName(rs.getString("patient_name"));
        a.setPatientPhone(rs.getString("patient_phone"));
        a.setDoctorId(rs.getLong("doctor_id"));
        a.setDoctorName(rs.getString("doctor_name"));
        a.setDeptName(rs.getString("dept_name"));
        Date d = rs.getDate("appt_date");
        if (d != null) {
            a.setApptDate(d.toLocalDate());
        }
        a.setApptTime(rs.getString("appt_time"));
        a.setStatus(rs.getString("status"));
        a.setCreatedBy(rs.getString("created_by"));
        return a;
    }
}
