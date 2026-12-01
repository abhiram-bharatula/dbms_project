package com.hospital.backend.dao;

import com.hospital.backend.model.Receptionist;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for RECEPTIONIST table in Oracle 11g.
 */
@Repository
public class ReceptionistDao {

    private final JdbcClient jdbcClient;

    public ReceptionistDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Receptionist> findAll() {
        return findAll(null);
    }

    public List<Receptionist> findAll(String search) {
        StringBuilder sql = new StringBuilder("""
            SELECT recep_id, full_name, username, phone, email
            FROM RECEPTIONIST
        """);

        boolean hasSearch = search != null && !search.trim().isEmpty();
        if (hasSearch) {
            sql.append("""
                WHERE LOWER(full_name) LIKE :query
                   OR LOWER(username) LIKE :query
                   OR phone LIKE :query
                   OR TO_CHAR(recep_id) LIKE :query
            """);
        }
        sql.append(" ORDER BY recep_id ASC");

        var query = jdbcClient.sql(sql.toString());
        if (hasSearch) {
            query = query.param("query", "%" + search.trim().toLowerCase() + "%");
        }

        return query.query((rs, rowNum) -> {
            Receptionist r = new Receptionist();
            r.setRecepId(rs.getLong("recep_id"));
            r.setFullName(rs.getString("full_name"));
            r.setUsername(rs.getString("username"));
            r.setPhone(rs.getString("phone"));
            r.setEmail(rs.getString("email"));
            return r;
        }).list();
    }

    public Optional<Receptionist> findById(Long id) {
        String sql = """
            SELECT recep_id, full_name, username, phone, email
            FROM RECEPTIONIST
            WHERE recep_id = :id
        """;
        return jdbcClient.sql(sql)
                .param("id", id)
                .query((rs, rowNum) -> {
                    Receptionist r = new Receptionist();
                    r.setRecepId(rs.getLong("recep_id"));
                    r.setFullName(rs.getString("full_name"));
                    r.setUsername(rs.getString("username"));
                    r.setPhone(rs.getString("phone"));
                    r.setEmail(rs.getString("email"));
                    return r;
                })
                .optional();
    }

    public boolean existsByUsername(String username, Long excludeRecepId) {
        String sql = "SELECT COUNT(*) FROM RECEPTIONIST WHERE LOWER(username) = LOWER(:username)"
                + (excludeRecepId != null ? " AND recep_id <> :excludeId" : "");

        var query = jdbcClient.sql(sql).param("username", username);
        if (excludeRecepId != null) {
            query = query.param("excludeId", excludeRecepId);
        }
        Integer count = query.query(Integer.class).single();
        return count != null && count > 0;
    }

    public Receptionist create(Receptionist r) {
        Long nextId = jdbcClient.sql("SELECT seq_receptionist.NEXTVAL FROM DUAL")
                .query(Long.class)
                .single();

        String sql = """
            INSERT INTO RECEPTIONIST (recep_id, full_name, username, password, phone, email)
            VALUES (:id, :fullName, :username, :password, :phone, :email)
        """;
        jdbcClient.sql(sql)
                .param("id", nextId)
                .param("fullName", r.getFullName())
                .param("username", r.getUsername())
                .param("password", r.getPassword())
                .param("phone", r.getPhone())
                .param("email", r.getEmail())
                .update();

        r.setRecepId(nextId);
        return r;
    }

    public void update(Receptionist r) {
        StringBuilder sql = new StringBuilder("""
            UPDATE RECEPTIONIST
            SET full_name = :fullName,
                username = :username,
                phone = :phone,
                email = :email
        """);

        if (r.getPassword() != null && !r.getPassword().isBlank()) {
            sql.append(", password = :password");
        }
        sql.append(" WHERE recep_id = :id");

        var query = jdbcClient.sql(sql.toString())
                .param("fullName", r.getFullName())
                .param("username", r.getUsername())
                .param("phone", r.getPhone())
                .param("email", r.getEmail())
                .param("id", r.getRecepId());

        if (r.getPassword() != null && !r.getPassword().isBlank()) {
            query = query.param("password", r.getPassword());
        }

        query.update();
    }

    public void delete(Long id) {
        String sql = "DELETE FROM RECEPTIONIST WHERE recep_id = :id";
        jdbcClient.sql(sql)
                .param("id", id)
                .update();
    }
}
