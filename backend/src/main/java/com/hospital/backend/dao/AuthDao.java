package com.hospital.backend.dao;

import com.hospital.backend.model.UserSession;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Handles database-level user authentication for Admin, Doctor, and Receptionist roles.
 */
@Repository
public class AuthDao {

    private final JdbcClient jdbcClient;

    public AuthDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /**
     * Authenticate an Admin against the existing ADMIN_HOSPITAL table.
     */
    public Optional<UserSession> authenticateAdmin(String username, String password) {
        String sql = "SELECT admin_id, username, password FROM ADMIN_HOSPITAL WHERE LOWER(username) = LOWER(:username)";
        return jdbcClient.sql(sql)
                .param("username", username)
                .query((rs, rowNum) -> {
                    String dbPass = rs.getString("password");
                    if (dbPass != null && dbPass.equals(password)) {
                        return new UserSession(
                                rs.getLong("admin_id"),
                                rs.getString("username"),
                                "admin",
                                "System Administrator"
                        );
                    }
                    return null;
                })
                .optional();
    }

    /**
     * Authenticate a Doctor against the DOCTOR table.
     */
    public Optional<UserSession> authenticateDoctor(String username, String password) {
        String sql = "SELECT doctor_id, full_name, username, password FROM DOCTOR WHERE LOWER(username) = LOWER(:username)";
        return jdbcClient.sql(sql)
                .param("username", username)
                .query((rs, rowNum) -> {
                    String dbPass = rs.getString("password");
                    if (dbPass != null && dbPass.equals(password)) {
                        return new UserSession(
                                rs.getLong("doctor_id"),
                                rs.getString("username"),
                                "doctor",
                                rs.getString("full_name")
                        );
                    }
                    return null;
                })
                .optional();
    }

    /**
     * Authenticate a Receptionist against the RECEPTIONIST table.
     */
    public Optional<UserSession> authenticateReceptionist(String username, String password) {
        String sql = "SELECT recep_id, full_name, username, password FROM RECEPTIONIST WHERE LOWER(username) = LOWER(:username)";
        return jdbcClient.sql(sql)
                .param("username", username)
                .query((rs, rowNum) -> {
                    String dbPass = rs.getString("password");
                    if (dbPass != null && dbPass.equals(password)) {
                        return new UserSession(
                                rs.getLong("recep_id"),
                                rs.getString("username"),
                                "receptionist",
                                rs.getString("full_name")
                        );
                    }
                    return null;
                })
                .optional();
    }
}
