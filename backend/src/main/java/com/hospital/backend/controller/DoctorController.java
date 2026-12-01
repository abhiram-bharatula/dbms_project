package com.hospital.backend.controller;

import com.hospital.backend.dao.AppointmentDao;
import com.hospital.backend.dao.MedicalRecordDao;
import com.hospital.backend.dao.PatientDao;
import com.hospital.backend.dao.StatsDao;
import com.hospital.backend.model.Appointment;
import com.hospital.backend.model.MedicalRecord;
import com.hospital.backend.model.Patient;
import com.hospital.backend.model.UserSession;
import com.hospital.backend.util.SecurityHelper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Controller for the Doctor module.
 */
@RestController
@RequestMapping("/api/doctor")
public class DoctorController {

    private final StatsDao statsDao;
    private final AppointmentDao appointmentDao;
    private final MedicalRecordDao medicalRecordDao;
    private final PatientDao patientDao;

    public DoctorController(
            StatsDao statsDao,
            AppointmentDao appointmentDao,
            MedicalRecordDao medicalRecordDao,
            PatientDao patientDao) {
        this.statsDao = statsDao;
        this.appointmentDao = appointmentDao;
        this.medicalRecordDao = medicalRecordDao;
        this.patientDao = patientDao;
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getDoctorStats(HttpServletRequest request) {
        UserSession doctor = SecurityHelper.requireRole(request, "doctor");
        Long doctorId = doctor.getUserId();

        long today = statsDao.getDoctorTodayAppointments(doctorId);
        long upcoming = statsDao.getDoctorUpcomingAppointments(doctorId);
        long completed = statsDao.getDoctorCompletedAppointments(doctorId);

        return ResponseEntity.ok(Map.of(
                "todayAppointments", today,
                "upcomingAppointments", upcoming,
                "completedAppointments", completed
        ));
    }

    @GetMapping("/appointments")
    public ResponseEntity<List<Appointment>> getMyAppointments(
            @RequestParam(defaultValue = "all") String filter,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        UserSession doctor = SecurityHelper.requireRole(request, "doctor");
        Long doctorId = doctor.getUserId();

        List<Appointment> list;
        if ("today".equalsIgnoreCase(filter)) {
            list = appointmentDao.findForDoctor(doctorId, LocalDate.now(), status, false);
        } else if ("upcoming".equalsIgnoreCase(filter)) {
            list = appointmentDao.findForDoctor(doctorId, null, status, true);
        } else {
            list = appointmentDao.findForDoctor(doctorId, null, status, false);
        }

        return ResponseEntity.ok(list);
    }

    @GetMapping("/appointments/{id}")
    public ResponseEntity<Appointment> getAppointmentDetail(@PathVariable Long id, HttpServletRequest request) {
        UserSession doctor = SecurityHelper.requireRole(request, "doctor");
        Appointment appt = appointmentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + id));

        if (!appt.getDoctorId().equals(doctor.getUserId())) {
            throw new SecurityException("You are not authorized to view this appointment.");
        }

        return ResponseEntity.ok(appt);
    }

    @PutMapping("/appointments/{id}/status")
    public ResponseEntity<Map<String, String>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {
        UserSession doctor = SecurityHelper.requireRole(request, "doctor");
        Appointment appt = appointmentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + id));

        if (!appt.getDoctorId().equals(doctor.getUserId())) {
            throw new SecurityException("You are not authorized to modify this appointment.");
        }

        String newStatus = body.get("status");
        if (newStatus == null || newStatus.isBlank()) {
            throw new IllegalArgumentException("Status is required.");
        }

        appointmentDao.updateStatus(id, newStatus);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Appointment status updated to " + newStatus));
    }

    @GetMapping("/patients/{patientId}")
    public ResponseEntity<Patient> getPatientDetail(@PathVariable Long patientId, HttpServletRequest request) {
        SecurityHelper.requireRole(request, "doctor");
        Patient patient = patientDao.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with ID: " + patientId));
        return ResponseEntity.ok(patient);
    }

    @GetMapping("/patients/{patientId}/records")
    public ResponseEntity<List<MedicalRecord>> getPatientMedicalHistory(
            @PathVariable Long patientId,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "doctor");
        return ResponseEntity.ok(medicalRecordDao.findByPatientId(patientId));
    }

    @PostMapping("/appointments/{id}/record")
    public ResponseEntity<MedicalRecord> addMedicalRecord(
            @PathVariable Long id,
            @RequestBody MedicalRecord record,
            HttpServletRequest request) {
        UserSession doctor = SecurityHelper.requireRole(request, "doctor");
        Appointment appt = appointmentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + id));

        if (!appt.getDoctorId().equals(doctor.getUserId())) {
            throw new SecurityException("You are not authorized to record diagnosis for this appointment.");
        }

        record.setApptId(id);
        record.setPatientId(appt.getPatientId());
        record.setDoctorId(doctor.getUserId());

        MedicalRecord saved = medicalRecordDao.create(record);

        // Mark appointment as COMPLETED
        appointmentDao.updateStatus(id, "COMPLETED");

        return ResponseEntity.ok(saved);
    }
}
