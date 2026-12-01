package com.hospital.backend.controller;

import com.hospital.backend.dao.*;
import com.hospital.backend.model.Appointment;
import com.hospital.backend.model.Bill;
import com.hospital.backend.model.Doctor;
import com.hospital.backend.model.Patient;
import com.hospital.backend.util.SecurityHelper;
import com.hospital.backend.util.ValidationHelper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Controller for the Receptionist module.
 */
@RestController
@RequestMapping("/api/receptionist")
public class ReceptionistController {

    private final StatsDao statsDao;
    private final PatientDao patientDao;
    private final DoctorDao doctorDao;
    private final AppointmentDao appointmentDao;
    private final BillDao billDao;

    public ReceptionistController(
            StatsDao statsDao,
            PatientDao patientDao,
            DoctorDao doctorDao,
            AppointmentDao appointmentDao,
            BillDao billDao) {
        this.statsDao = statsDao;
        this.patientDao = patientDao;
        this.doctorDao = doctorDao;
        this.appointmentDao = appointmentDao;
        this.billDao = billDao;
    }

    // --- DASHBOARD STATS ---

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats(HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        var overall = statsDao.getOverallStats();
        return ResponseEntity.ok(Map.of(
                "todayAppointments", overall.getTodayAppointments(),
                "totalPatients", overall.getTotalPatients(),
                "unpaidBillsCount", overall.getUnpaidBillsCount()
        ));
    }

    // --- PATIENT MANAGEMENT ---

    @GetMapping("/patients")
    public ResponseEntity<List<Patient>> getPatients(
            @RequestParam(required = false) String search,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        return ResponseEntity.ok(patientDao.findAll(search));
    }

    @PostMapping("/patients")
    public ResponseEntity<Patient> registerPatient(
            @RequestBody Patient patient,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        ValidationHelper.validateFullName(patient.getFullName());
        ValidationHelper.validatePhone(patient.getPhone());
        return ResponseEntity.ok(patientDao.create(patient));
    }

    @GetMapping("/patients/{id}")
    public ResponseEntity<Patient> getPatient(@PathVariable Long id, HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        Patient p = patientDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with ID: " + id));
        return ResponseEntity.ok(p);
    }

    @PutMapping("/patients/{id}")
    public ResponseEntity<Map<String, String>> updatePatient(
            @PathVariable Long id,
            @RequestBody Patient patient,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        ValidationHelper.validateFullName(patient.getFullName());
        ValidationHelper.validatePhone(patient.getPhone());
        patient.setPatientId(id);
        patientDao.update(patient);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Patient details updated successfully."));
    }

    // --- DOCTORS FOR BOOKING ---

    @GetMapping("/doctors")
    public ResponseEntity<List<Doctor>> getAvailableDoctors(HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        return ResponseEntity.ok(doctorDao.findAll());
    }

    // --- APPOINTMENTS ---

    @GetMapping("/appointments")
    public ResponseEntity<List<Appointment>> getAppointments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        return ResponseEntity.ok(appointmentDao.findAll(date, doctorId, status));
    }

    @PostMapping("/appointments")
    public ResponseEntity<Appointment> bookAppointment(
            @RequestBody Appointment appt,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");

        if (appt.getPatientId() == null || appt.getDoctorId() == null ||
            appt.getApptDate() == null || appt.getApptTime() == null || appt.getApptTime().isBlank()) {
            throw new IllegalArgumentException("Patient, doctor, appointment date, and time slot are required.");
        }

        // Validate patient exists
        if (patientDao.findById(appt.getPatientId()).isEmpty()) {
            throw new IllegalArgumentException("Selected patient does not exist.");
        }

        // Validate doctor exists
        if (doctorDao.findById(appt.getDoctorId()).isEmpty()) {
            throw new IllegalArgumentException("Selected doctor does not exist.");
        }

        // Conflict check
        if (appointmentDao.hasConflict(appt.getDoctorId(), appt.getApptDate(), appt.getApptTime(), null)) {
            throw new IllegalStateException("Doctor already has an active appointment at " + appt.getApptTime() + " on " + appt.getApptDate() + ". Please choose another slot.");
        }

        appt.setCreatedBy("RECEPTIONIST");
        appt.setStatus("BOOKED");
        return ResponseEntity.ok(appointmentDao.create(appt));
    }

    @PutMapping("/appointments/{id}/reschedule")
    public ResponseEntity<Map<String, String>> reschedule(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");

        Appointment appt = appointmentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + id));

        String dateStr = body.get("apptDate");
        String timeStr = body.get("apptTime");

        if (dateStr == null || dateStr.isBlank() || timeStr == null || timeStr.isBlank()) {
            throw new IllegalArgumentException("New appointment date and time are required.");
        }

        LocalDate newDate = LocalDate.parse(dateStr);

        // Check conflict
        if (appointmentDao.hasConflict(appt.getDoctorId(), newDate, timeStr, id)) {
            throw new IllegalStateException("Doctor already has an appointment at " + timeStr + " on " + newDate + ".");
        }

        appointmentDao.reschedule(id, newDate, timeStr);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Appointment rescheduled to " + newDate + " at " + timeStr));
    }

    @PutMapping("/appointments/{id}/cancel")
    public ResponseEntity<Map<String, String>> cancelAppointment(
            @PathVariable Long id,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        appointmentDao.updateStatus(id, "CANCELLED");
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Appointment cancelled successfully."));
    }

    // --- BILLING ---

    @GetMapping("/bills")
    public ResponseEntity<List<Bill>> getBills(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        return ResponseEntity.ok(billDao.findAll(status, date));
    }

    @GetMapping("/bills/{id}")
    public ResponseEntity<Bill> getBill(@PathVariable Long id, HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        Bill bill = billDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bill not found with ID: " + id));
        return ResponseEntity.ok(bill);
    }

    @PostMapping("/bills")
    public ResponseEntity<Bill> generateBill(
            @RequestBody Bill bill,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");

        if (bill.getPatientId() == null) {
            throw new IllegalArgumentException("Patient is required to generate a bill.");
        }
        if (bill.getAmount() == null || bill.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Billing amount must be greater than zero.");
        }

        if (bill.getStatus() == null || bill.getStatus().isBlank()) {
            bill.setStatus("UNPAID");
        }

        return ResponseEntity.ok(billDao.create(bill));
    }

    @PutMapping("/bills/{id}/pay")
    public ResponseEntity<Map<String, String>> markBillPaid(
            @PathVariable Long id,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "receptionist", "admin");
        billDao.updateStatus(id, "PAID");
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Bill #" + id + " marked as PAID."));
    }
}
