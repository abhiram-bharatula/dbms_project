package com.hospital.backend.dao;

import com.hospital.backend.model.Doctor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for DOCTOR table in Oracle 11g.
 */
@Repository
public class DoctorDao {

    private final JdbcClient jdbcClient;

    public DoctorDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Doctor> findAll() {
        return findAll(null);
    }

    public List<Doctor> findAll(String search) {
        StringBuilder sql = new StringBuilder("""
            SELECT d.doctor_id, d.full_name, d.username, d.specialization,
                   d.phone, d.email, d.dept_id, dept.dept_name
            FROM DOCTOR d
            JOIN DEPARTMENT dept ON d.dept_id = dept.dept_id
        """);

        boolean hasSearch = search != null && !search.trim().isEmpty();
        if (hasSearch) {
            sql.append("""
                WHERE LOWER(d.full_name) LIKE :query
                   OR LOWER(d.username) LIKE :query
                   OR LOWER(d.specialization) LIKE :query
                   OR LOWER(dept.dept_name) LIKE :query
                   OR d.phone LIKE :query
                   OR TO_CHAR(d.doctor_id) LIKE :query
            """);
        }
        sql.append(" ORDER BY d.doctor_id ASC");

        var query = jdbcClient.sql(sql.toString());
        if (hasSearch) {
            query = query.param("query", "%" + search.trim().toLowerCase() + "%");
        }

        return query.query((rs, rowNum) -> {
            Doctor doc = new Doctor();
            doc.setDoctorId(rs.getLong("doctor_id"));
            doc.setFullName(rs.getString("full_name"));
            doc.setUsername(rs.getString("username"));
            doc.setSpecialization(rs.getString("specialization"));
            doc.setPhone(rs.getString("phone"));
            doc.setEmail(rs.getString("email"));
            doc.setDeptId(rs.getInt("dept_id"));
            doc.setDeptName(rs.getString("dept_name"));
            return doc;
        }).list();
    }

    public Optional<Doctor> findById(Long id) {
        String sql = """
            SELECT d.doctor_id, d.full_name, d.username, d.specialization,
                   d.phone, d.email, d.dept_id, dept.dept_name
            FROM DOCTOR d
            JOIN DEPARTMENT dept ON d.dept_id = dept.dept_id
            WHERE d.doctor_id = :id
        """;
        return jdbcClient.sql(sql)
                .param("id", id)
                .query((rs, rowNum) -> {
                    Doctor doc = new Doctor();
                    doc.setDoctorId(rs.getLong("doctor_id"));
                    doc.setFullName(rs.getString("full_name"));
                    doc.setUsername(rs.getString("username"));
                    doc.setSpecialization(rs.getString("specialization"));
                    doc.setPhone(rs.getString("phone"));
                    doc.setEmail(rs.getString("email"));
                    doc.setDeptId(rs.getInt("dept_id"));
                    doc.setDeptName(rs.getString("dept_name"));
                    return doc;
                })
                .optional();
    }

    public boolean existsByUsername(String username, Long excludeDoctorId) {
        String sql = "SELECT COUNT(*) FROM DOCTOR WHERE LOWER(username) = LOWER(:username)"
                + (excludeDoctorId != null ? " AND doctor_id <> :excludeId" : "");

        var query = jdbcClient.sql(sql).param("username", username);
        if (excludeDoctorId != null) {
            query = query.param("excludeId", excludeDoctorId);
        }
        Integer count = query.query(Integer.class).single();
        return count != null && count > 0;
    }

    public Doctor create(Doctor doc) {
        Long nextId = jdbcClient.sql("SELECT seq_doctor.NEXTVAL FROM DUAL")
                .query(Long.class)
                .single();

        String sql = """
            INSERT INTO DOCTOR (doctor_id, full_name, username, password, specialization, phone, email, dept_id)
            VALUES (:id, :fullName, :username, :password, :spec, :phone, :email, :deptId)
        """;
        jdbcClient.sql(sql)
                .param("id", nextId)
                .param("fullName", doc.getFullName())
                .param("username", doc.getUsername())
                .param("password", doc.getPassword())
                .param("spec", doc.getSpecialization())
                .param("phone", doc.getPhone())
                .param("email", doc.getEmail())
                .param("deptId", doc.getDeptId())
                .update();

        doc.setDoctorId(nextId);
        return doc;
    }

    public void update(Doctor doc) {
        StringBuilder sql = new StringBuilder("""
            UPDATE DOCTOR
            SET full_name = :fullName,
                username = :username,
                specialization = :spec,
                phone = :phone,
                email = :email,
                dept_id = :deptId
        """);

        if (doc.getPassword() != null && !doc.getPassword().isBlank()) {
            sql.append(", password = :password");
        }
        sql.append(" WHERE doctor_id = :id");

        var query = jdbcClient.sql(sql.toString())
                .param("fullName", doc.getFullName())
                .param("username", doc.getUsername())
                .param("spec", doc.getSpecialization())
                .param("phone", doc.getPhone())
                .param("email", doc.getEmail())
                .param("deptId", doc.getDeptId())
                .param("id", doc.getDoctorId());

        if (doc.getPassword() != null && !doc.getPassword().isBlank()) {
            query = query.param("password", doc.getPassword());
        }

        query.update();
    }

    public int countAppointments(Long doctorId) {
        String sql = "SELECT COUNT(*) FROM APPOINTMENT WHERE doctor_id = :id";
        return jdbcClient.sql(sql)
                .param("id", doctorId)
                .query(Integer.class)
                .single();
    }

    public void delete(Long id) {
        String sql = "DELETE FROM DOCTOR WHERE doctor_id = :id";
        jdbcClient.sql(sql)
                .param("id", id)
                .update();
    }
}
