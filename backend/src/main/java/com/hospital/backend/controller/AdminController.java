package com.hospital.backend.controller;

import com.hospital.backend.dao.*;
import com.hospital.backend.model.*;
import com.hospital.backend.util.SecurityHelper;
import com.hospital.backend.util.ValidationHelper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Controller for the Hospital Administrator module.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final StatsDao statsDao;
    private final DepartmentDao departmentDao;
    private final DoctorDao doctorDao;
    private final ReceptionistDao receptionistDao;
    private final PatientDao patientDao;
    private final AppointmentDao appointmentDao;
    private final BillDao billDao;

    public AdminController(
            StatsDao statsDao,
            DepartmentDao departmentDao,
            DoctorDao doctorDao,
            ReceptionistDao receptionistDao,
            PatientDao patientDao,
            AppointmentDao appointmentDao,
            BillDao billDao) {
        this.statsDao = statsDao;
        this.departmentDao = departmentDao;
        this.doctorDao = doctorDao;
        this.receptionistDao = receptionistDao;
        this.patientDao = patientDao;
        this.appointmentDao = appointmentDao;
        this.billDao = billDao;
    }

    // --- DASHBOARD METRICS ---

    @GetMapping("/stats")
    public ResponseEntity<DashboardStats> getStats(HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        return ResponseEntity.ok(statsDao.getOverallStats());
    }

    // --- DEPARTMENTS ---

    @GetMapping("/departments")
    public ResponseEntity<List<Department>> getDepartments(HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin", "receptionist", "doctor");
        return ResponseEntity.ok(departmentDao.findAll());
    }

    @PostMapping("/departments")
    public ResponseEntity<Department> createDepartment(@RequestBody Department dept, HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        if (dept.getDeptName() == null || dept.getDeptName().isBlank()) {
            throw new IllegalArgumentException("Department name cannot be empty.");
        }
        return ResponseEntity.ok(departmentDao.create(dept));
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<Map<String, String>> updateDepartment(
            @PathVariable Integer id,
            @RequestBody Department dept,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        dept.setDeptId(id);
        departmentDao.update(dept);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Department updated successfully."));
    }

    @DeleteMapping("/departments/{id}")
    public ResponseEntity<Map<String, String>> deleteDepartment(
            @PathVariable Integer id,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        int docCount = departmentDao.countDoctorsInDepartment(id);
        if (docCount > 0) {
            throw new IllegalStateException("Cannot delete department because " + docCount + " doctor(s) are assigned to it.");
        }
        departmentDao.delete(id);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Department deleted successfully."));
    }

    // --- DOCTORS ---

    @GetMapping("/doctors")
    public ResponseEntity<List<Doctor>> getDoctors(
            @RequestParam(required = false) String search,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin", "receptionist");
        return ResponseEntity.ok(doctorDao.findAll(search));
    }

    @PostMapping("/doctors")
    public ResponseEntity<Doctor> createDoctor(@RequestBody Doctor doc, HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        ValidationHelper.validateFullName(doc.getFullName());
        ValidationHelper.validateUsername(doc.getUsername());
        ValidationHelper.validatePhone(doc.getPhone());
        ValidationHelper.validateEmail(doc.getEmail());
        if (doc.getPassword() == null || doc.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (doc.getDeptId() == null) {
            throw new IllegalArgumentException("Department is required.");
        }
        if (doctorDao.existsByUsername(doc.getUsername().trim(), null)) {
            throw new IllegalStateException("Username '" + doc.getUsername() + "' is already taken.");
        }
        return ResponseEntity.ok(doctorDao.create(doc));
    }

    @PutMapping("/doctors/{id}")
    public ResponseEntity<Map<String, String>> updateDoctor(
            @PathVariable Long id,
            @RequestBody Doctor doc,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        ValidationHelper.validateFullName(doc.getFullName());
        ValidationHelper.validateUsername(doc.getUsername());
        ValidationHelper.validatePhone(doc.getPhone());
        ValidationHelper.validateEmail(doc.getEmail());
        if (doctorDao.existsByUsername(doc.getUsername().trim(), id)) {
            throw new IllegalStateException("Username '" + doc.getUsername() + "' is already taken by another doctor.");
        }
        doc.setDoctorId(id);
        doctorDao.update(doc);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Doctor updated successfully."));
    }

    @DeleteMapping("/doctors/{id}")
    public ResponseEntity<Map<String, String>> deleteDoctor(
            @PathVariable Long id,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        int apptCount = doctorDao.countAppointments(id);
        if (apptCount > 0) {
            throw new IllegalStateException("Cannot delete doctor because " + apptCount + " appointment(s) exist for them. Reassign or cancel them first.");
        }
        doctorDao.delete(id);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Doctor removed successfully."));
    }

    // --- RECEPTIONISTS ---

    @GetMapping("/receptionists")
    public ResponseEntity<List<Receptionist>> getReceptionists(
            @RequestParam(required = false) String search,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        return ResponseEntity.ok(receptionistDao.findAll(search));
    }

    @PostMapping("/receptionists")
    public ResponseEntity<Receptionist> createReceptionist(@RequestBody Receptionist r, HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        ValidationHelper.validateFullName(r.getFullName());
        ValidationHelper.validateUsername(r.getUsername());
        ValidationHelper.validatePhone(r.getPhone());
        ValidationHelper.validateEmail(r.getEmail());
        if (r.getPassword() == null || r.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (receptionistDao.existsByUsername(r.getUsername().trim(), null)) {
            throw new IllegalStateException("Username '" + r.getUsername() + "' is already taken.");
        }
        return ResponseEntity.ok(receptionistDao.create(r));
    }

    @PutMapping("/receptionists/{id}")
    public ResponseEntity<Map<String, String>> updateReceptionist(
            @PathVariable Long id,
            @RequestBody Receptionist r,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        ValidationHelper.validateFullName(r.getFullName());
        ValidationHelper.validateUsername(r.getUsername());
        ValidationHelper.validatePhone(r.getPhone());
        ValidationHelper.validateEmail(r.getEmail());
        if (receptionistDao.existsByUsername(r.getUsername().trim(), id)) {
            throw new IllegalStateException("Username '" + r.getUsername() + "' is already taken by another receptionist.");
        }
        r.setRecepId(id);
        receptionistDao.update(r);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Receptionist updated successfully."));
    }

    @DeleteMapping("/receptionists/{id}")
    public ResponseEntity<Map<String, String>> deleteReceptionist(
            @PathVariable Long id,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        receptionistDao.delete(id);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Receptionist removed successfully."));
    }

    // --- PATIENTS ---

    @GetMapping("/patients")
    public ResponseEntity<List<Patient>> getPatients(
            @RequestParam(required = false) String search,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin", "receptionist", "doctor");
        return ResponseEntity.ok(patientDao.findAll(search));
    }

    @PostMapping("/patients")
    public ResponseEntity<Patient> createPatient(@RequestBody Patient p, HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin", "receptionist");
        ValidationHelper.validateFullName(p.getFullName());
        ValidationHelper.validatePhone(p.getPhone());
        return ResponseEntity.ok(patientDao.create(p));
    }

    @PutMapping("/patients/{id}")
    public ResponseEntity<Map<String, String>> updatePatient(
            @PathVariable Long id,
            @RequestBody Patient p,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin", "receptionist");
        ValidationHelper.validateFullName(p.getFullName());
        ValidationHelper.validatePhone(p.getPhone());
        p.setPatientId(id);
        patientDao.update(p);
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Patient updated successfully."));
    }

    // --- APPOINTMENTS & BILLING OVERVIEW ---

    @GetMapping("/appointments")
    public ResponseEntity<List<Appointment>> getAppointments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        return ResponseEntity.ok(appointmentDao.findAll(date, doctorId, status, search));
    }

    @GetMapping("/bills")
    public ResponseEntity<List<Bill>> getBills(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String search,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin");
        return ResponseEntity.ok(billDao.findAll(status, date, search));
    }
}
