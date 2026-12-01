package com.hospital.backend.dao;

import com.hospital.backend.model.MedicalRecord;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for MEDICAL_RECORD table in Oracle 11g.
 */
@Repository
public class MedicalRecordDao {

    private final JdbcClient jdbcClient;

    public MedicalRecordDao(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<MedicalRecord> findByPatientId(Long patientId) {
        String sql = """
            SELECT m.record_id, m.appt_id, m.patient_id, p.full_name AS patient_name,
                   m.doctor_id, d.full_name AS doctor_name,
                   m.diagnosis, m.prescription, m.notes, m.record_date
            FROM MEDICAL_RECORD m
            JOIN PATIENT p ON m.patient_id = p.patient_id
            JOIN DOCTOR d ON m.doctor_id = d.doctor_id
            WHERE m.patient_id = :patientId
            ORDER BY m.record_date DESC, m.record_id DESC
        """;
        return jdbcClient.sql(sql)
                .param("patientId", patientId)
                .query((rs, rowNum) -> mapRow(rs))
                .list();
    }

    public Optional<MedicalRecord> findByApptId(Long apptId) {
        String sql = """
            SELECT m.record_id, m.appt_id, m.patient_id, p.full_name AS patient_name,
                   m.doctor_id, d.full_name AS doctor_name,
                   m.diagnosis, m.prescription, m.notes, m.record_date
            FROM MEDICAL_RECORD m
            JOIN PATIENT p ON m.patient_id = p.patient_id
            JOIN DOCTOR d ON m.doctor_id = d.doctor_id
            WHERE m.appt_id = :apptId
        """;
        return jdbcClient.sql(sql)
                .param("apptId", apptId)
                .query((rs, rowNum) -> mapRow(rs))
                .optional();
    }

    public MedicalRecord create(MedicalRecord mr) {
        Long nextId = jdbcClient.sql("SELECT seq_medical_record.NEXTVAL FROM DUAL")
                .query(Long.class)
                .single();

        String sql = """
            INSERT INTO MEDICAL_RECORD (record_id, appt_id, patient_id, doctor_id, diagnosis, prescription, notes, record_date)
            VALUES (:id, :apptId, :patientId, :doctorId, :diag, :presc, :notes, SYSDATE)
        """;

        jdbcClient.sql(sql)
                .param("id", nextId)
                .param("apptId", mr.getApptId())
                .param("patientId", mr.getPatientId())
                .param("doctorId", mr.getDoctorId())
                .param("diag", mr.getDiagnosis())
                .param("presc", mr.getPrescription())
                .param("notes", mr.getNotes())
                .update();

        mr.setRecordId(nextId);
        return mr;
    }

    private MedicalRecord mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        MedicalRecord mr = new MedicalRecord();
        mr.setRecordId(rs.getLong("record_id"));
        mr.setApptId(rs.getLong("appt_id"));
        mr.setPatientId(rs.getLong("patient_id"));
        mr.setPatientName(rs.getString("patient_name"));
        mr.setDoctorId(rs.getLong("doctor_id"));
        mr.setDoctorName(rs.getString("doctor_name"));
        mr.setDiagnosis(rs.getString("diagnosis"));
        mr.setPrescription(rs.getString("prescription"));
        mr.setNotes(rs.getString("notes"));
        Date d = rs.getDate("record_date");
        if (d != null) {
            mr.setRecordDate(d.toLocalDate());
        }
        return mr;
    }
}
