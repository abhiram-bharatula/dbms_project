package com.hospital.backend.dao;

import com.hospital.backend.model.Department;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for DEPARTMENT table in Oracle 11g.
 */
@Repository
public class DepartmentDao {

    private final JdbcClient jdbcClient;

    public DepartmentDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Department> findAll() {
        String sql = """
            SELECT d.dept_id, d.dept_name, d.description, COUNT(doc.doctor_id) AS doctor_count
            FROM DEPARTMENT d
            LEFT JOIN DOCTOR doc ON d.dept_id = doc.dept_id
            GROUP BY d.dept_id, d.dept_name, d.description
            ORDER BY d.dept_id ASC
        """;
        return jdbcClient.sql(sql)
                .query((rs, rowNum) -> {
                    Department dept = new Department(
                            rs.getInt("dept_id"),
                            rs.getString("dept_name"),
                            rs.getString("description")
                    );
                    dept.setDoctorCount(rs.getInt("doctor_count"));
                    return dept;
                })
                .list();
    }

    public Optional<Department> findById(Integer id) {
        String sql = "SELECT dept_id, dept_name, description FROM DEPARTMENT WHERE dept_id = :id";
        return jdbcClient.sql(sql)
                .param("id", id)
                .query(Department.class)
                .optional();
    }

    public Department create(Department dept) {
        Integer nextId = jdbcClient.sql("SELECT seq_department.NEXTVAL FROM DUAL")
                .query(Integer.class)
                .single();

        String sql = "INSERT INTO DEPARTMENT (dept_id, dept_name, description) VALUES (:id, :name, :desc)";
        jdbcClient.sql(sql)
                .param("id", nextId)
                .param("name", dept.getDeptName())
                .param("desc", dept.getDescription())
                .update();

        dept.setDeptId(nextId);
        dept.setDoctorCount(0);
        return dept;
    }

    public void update(Department dept) {
        String sql = "UPDATE DEPARTMENT SET dept_name = :name, description = :desc WHERE dept_id = :id";
        jdbcClient.sql(sql)
                .param("name", dept.getDeptName())
                .param("desc", dept.getDescription())
                .param("id", dept.getDeptId())
                .update();
    }

    public int countDoctorsInDepartment(Integer deptId) {
        String sql = "SELECT COUNT(*) FROM DOCTOR WHERE dept_id = :id";
        return jdbcClient.sql(sql)
                .param("id", deptId)
                .query(Integer.class)
                .single();
    }

    public void delete(Integer id) {
        String sql = "DELETE FROM DEPARTMENT WHERE dept_id = :id";
        jdbcClient.sql(sql)
                .param("id", id)
                .update();
    }
}
