package com.hospital.backend.dao;

import com.hospital.backend.model.Patient;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for PATIENT table in Oracle 11g.
 */
@Repository
public class PatientDao {

    private final JdbcClient jdbcClient;

    public PatientDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Patient> findAll(String search) {
        StringBuilder sql = new StringBuilder("""
            SELECT patient_id, full_name, gender, dob, phone, address
            FROM PATIENT
        """);

        boolean hasSearch = search != null && !search.trim().isEmpty();
        if (hasSearch) {
            sql.append("""
                WHERE LOWER(full_name) LIKE :query
                   OR phone LIKE :query
                   OR TO_CHAR(patient_id) LIKE :query
            """);
        }
        sql.append(" ORDER BY patient_id DESC");

        var query = jdbcClient.sql(sql.toString());
        if (hasSearch) {
            query = query.param("query", "%" + search.trim().toLowerCase() + "%");
        }

        return query.query((rs, rowNum) -> {
            Patient p = new Patient();
            p.setPatientId(rs.getLong("patient_id"));
            p.setFullName(rs.getString("full_name"));
            p.setGender(rs.getString("gender"));
            Date dbDob = rs.getDate("dob");
            if (dbDob != null) {
                p.setDob(dbDob.toLocalDate());
            }
            p.setPhone(rs.getString("phone"));
            p.setAddress(rs.getString("address"));
            return p;
        }).list();
    }

    public Optional<Patient> findById(Long id) {
        String sql = """
            SELECT patient_id, full_name, gender, dob, phone, address
            FROM PATIENT
            WHERE patient_id = :id
        """;
        return jdbcClient.sql(sql)
                .param("id", id)
                .query((rs, rowNum) -> {
                    Patient p = new Patient();
                    p.setPatientId(rs.getLong("patient_id"));
                    p.setFullName(rs.getString("full_name"));
                    p.setGender(rs.getString("gender"));
                    Date dbDob = rs.getDate("dob");
                    if (dbDob != null) {
                        p.setDob(dbDob.toLocalDate());
                    }
                    p.setPhone(rs.getString("phone"));
                    p.setAddress(rs.getString("address"));
                    return p;
                })
                .optional();
    }

    public Patient create(Patient p) {
        Long nextId = jdbcClient.sql("SELECT seq_patient.NEXTVAL FROM DUAL")
                .query(Long.class)
                .single();

        String sql = """
            INSERT INTO PATIENT (patient_id, full_name, gender, dob, phone, address)
            VALUES (:id, :fullName, :gender, :dob, :phone, :address)
        """;

        jdbcClient.sql(sql)
                .param("id", nextId)
                .param("fullName", p.getFullName())
                .param("gender", p.getGender())
                .param("dob", p.getDob() != null ? Date.valueOf(p.getDob()) : null)
                .param("phone", p.getPhone())
                .param("address", p.getAddress())
                .update();

        p.setPatientId(nextId);
        return p;
    }

    public void update(Patient p) {
        String sql = """
            UPDATE PATIENT
            SET full_name = :fullName,
                gender = :gender,
                dob = :dob,
                phone = :phone,
                address = :address
            WHERE patient_id = :id
        """;

        jdbcClient.sql(sql)
                .param("fullName", p.getFullName())
                .param("gender", p.getGender())
                .param("dob", p.getDob() != null ? Date.valueOf(p.getDob()) : null)
                .param("phone", p.getPhone())
                .param("address", p.getAddress())
                .param("id", p.getPatientId())
                .update();
    }

    public int countAppointments(Long patientId) {
        String sql = "SELECT COUNT(*) FROM APPOINTMENT WHERE patient_id = :id";
        return jdbcClient.sql(sql)
                .param("id", patientId)
                .query(Integer.class)
                .single();
    }
}
