package com.hospital.backend.controller;

import com.hospital.backend.dao.*;
import com.hospital.backend.model.*;
import com.hospital.backend.util.SecurityHelper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Controller for unified system-wide search across Doctors, Patients,
 * Receptionists, Appointments, and Bills.
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final DoctorDao doctorDao;
    private final PatientDao patientDao;
    private final ReceptionistDao receptionistDao;
    private final AppointmentDao appointmentDao;
    private final BillDao billDao;

    public SearchController(
            DoctorDao doctorDao,
            PatientDao patientDao,
            ReceptionistDao receptionistDao,
            AppointmentDao appointmentDao,
            BillDao billDao) {
        this.doctorDao = doctorDao;
        this.patientDao = patientDao;
        this.receptionistDao = receptionistDao;
        this.appointmentDao = appointmentDao;
        this.billDao = billDao;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> search(
            @RequestParam(defaultValue = "all") String type,
            @RequestParam(required = false) String query,
            HttpServletRequest request) {
        SecurityHelper.requireRole(request, "admin", "receptionist", "doctor");

        List<Map<String, Object>> results = new ArrayList<>();
        String q = (query != null) ? query.trim() : "";
        String entityType = type.toLowerCase();

        // 1. DOCTOR
        if (entityType.equals("all") || entityType.equals("doctor")) {
            List<Doctor> doctors = doctorDao.findAll(q);
            for (Doctor d : doctors) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("entityType", "DOCTOR");
                item.put("id", d.getDoctorId());
                item.put("title", "Dr. " + d.getFullName());
                item.put("subtitle", (d.getSpecialization() != null ? d.getSpecialization() : "General") + " • " + (d.getDeptName() != null ? d.getDeptName() : "No Department"));
                item.put("badge", "Doctor #" + d.getDoctorId());
                item.put("phone", d.getPhone() != null ? d.getPhone() : "-");
                item.put("email", d.getEmail() != null ? d.getEmail() : "-");
                item.put("raw", d);
                results.add(item);
            }
        }

        // 2. PATIENT
        if (entityType.equals("all") || entityType.equals("patient")) {
            List<Patient> patients = patientDao.findAll(q);
            for (Patient p : patients) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("entityType", "PATIENT");
                item.put("id", p.getPatientId());
                item.put("title", p.getFullName());
                item.put("subtitle", "Gender: " + (p.getGender() != null ? p.getGender() : "-") + " • DOB: " + (p.getDob() != null ? p.getDob().toString() : "-"));
                item.put("badge", "Patient #" + p.getPatientId());
                item.put("phone", p.getPhone() != null ? p.getPhone() : "-");
                item.put("address", p.getAddress() != null ? p.getAddress() : "-");
                item.put("raw", p);
                results.add(item);
            }
        }

        // 3. RECEPTIONIST
        if (entityType.equals("all") || entityType.equals("receptionist")) {
            List<Receptionist> receptionists = receptionistDao.findAll(q);
            for (Receptionist r : receptionists) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("entityType", "RECEPTIONIST");
                item.put("id", r.getRecepId());
                item.put("title", r.getFullName());
                item.put("subtitle", "Username: " + r.getUsername());
                item.put("badge", "Receptionist #" + r.getRecepId());
                item.put("phone", r.getPhone() != null ? r.getPhone() : "-");
                item.put("email", r.getEmail() != null ? r.getEmail() : "-");
                item.put("raw", r);
                results.add(item);
            }
        }

        // 4. APPOINTMENT
        if (entityType.equals("all") || entityType.equals("appointment")) {
            List<Appointment> appts = appointmentDao.findAll(null, null, null, q);
            for (Appointment a : appts) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("entityType", "APPOINTMENT");
                item.put("id", a.getApptId());
                item.put("title", "Appointment #" + a.getApptId() + " — " + a.getPatientName());
                item.put("subtitle", "Dr. " + a.getDoctorName() + " (" + (a.getDeptName() != null ? a.getDeptName() : "") + ") • " + a.getApptDate() + " at " + a.getApptTime());
                item.put("badge", a.getStatus());
                item.put("patientId", a.getPatientId());
                item.put("doctorId", a.getDoctorId());
                item.put("raw", a);
                results.add(item);
            }
        }

        // 5. BILL
        if (entityType.equals("all") || entityType.equals("bill")) {
            List<Bill> bills = billDao.findAll(null, null, q);
            for (Bill b : bills) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("entityType", "BILL");
                item.put("id", b.getBillId());
                item.put("title", "Invoice #" + b.getBillId() + " — " + b.getPatientName());
                item.put("subtitle", "Amount: ₹" + b.getAmount() + " • Date: " + b.getBillDate());
                item.put("badge", b.getStatus());
                item.put("raw", b);
                results.add(item);
            }
        }

        return ResponseEntity.ok(results);
    }
}
