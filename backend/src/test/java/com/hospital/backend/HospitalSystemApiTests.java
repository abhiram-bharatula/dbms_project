package com.hospital.backend;

import com.hospital.backend.controller.AdminController;
import com.hospital.backend.controller.AuthController;
import com.hospital.backend.controller.PingController;
import com.hospital.backend.model.DashboardStats;
import com.hospital.backend.model.LoginRequest;
import com.hospital.backend.model.UserSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class HospitalSystemApiTests {

    @Autowired
    private PingController pingController;

    @Autowired
    private AuthController authController;

    @Autowired
    private AdminController adminController;

    @Test
    @DisplayName("GET /api/ping should return DB connected status against Oracle 11g")
    void testPingEndpoint() {
        Map<String, Object> response = pingController.ping();
        assertNotNull(response);
        assertEquals("ok", response.get("status"));
        assertEquals("connected", response.get("db"));
        assertEquals(1, response.get("select1"));
    }

    @Test
    @DisplayName("POST /api/auth/login with valid admin credentials succeeds")
    void testAdminLoginSuccess() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        LoginRequest loginReq = new LoginRequest("admin", "admin123", "admin");

        ResponseEntity<?> response = authController.login(loginReq, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals("ok", body.get("status"));

        UserSession user = (UserSession) body.get("user");
        assertNotNull(user);
        assertEquals("admin", user.getRole());
        assertEquals("admin", user.getUsername());
    }

    @Test
    @DisplayName("POST /api/auth/login with invalid password fails with 401 UNAUTHORIZED")
    void testAdminLoginFailure() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        LoginRequest loginReq = new LoginRequest("admin", "wrong_pass", "admin");

        ResponseEntity<?> response = authController.login(loginReq, request);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    @DisplayName("GET /api/admin/stats without session throws SecurityException")
    void testAdminStatsUnauthenticated() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertThrows(SecurityException.class, () -> adminController.getStats(request));
    }

    @Test
    @DisplayName("GET /api/admin/stats with doctor role throws SecurityException")
    void testAdminStatsWrongRole() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(
                AuthController.SESSION_USER_KEY,
                new UserSession(101L, "dr_smith", "doctor", "Dr. Smith")
        );

        assertThrows(SecurityException.class, () -> adminController.getStats(request));
    }

    @Test
    @DisplayName("GET /api/admin/stats with valid admin session returns metrics")
    void testAdminStatsWithAdminSession() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(
                AuthController.SESSION_USER_KEY,
                new UserSession(1L, "admin", "admin", "System Administrator")
        );

        ResponseEntity<DashboardStats> response = adminController.getStats(request);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        DashboardStats stats = response.getBody();
        assertNotNull(stats);
        assertTrue(stats.getTotalDoctors() >= 0);
        assertTrue(stats.getTotalPatients() >= 0);
        assertTrue(stats.getTotalAppointments() >= 0);
    }

    @Test
    @DisplayName("GET /api/auth/me returns current authenticated user")
    void testGetAuthMe() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(
                AuthController.SESSION_USER_KEY,
                new UserSession(1L, "admin", "admin", "System Administrator")
        );

        ResponseEntity<?> response = authController.getCurrentUser(request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Autowired
    private com.hospital.backend.controller.ReceptionistController receptionistController;

    @Test
    @DisplayName("Create doctor with invalid phone '810661928t' throws IllegalArgumentException")
    void testDoctorInvalidPhoneRejected() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(
                AuthController.SESSION_USER_KEY,
                new UserSession(1L, "admin", "admin", "System Administrator")
        );

        com.hospital.backend.model.Doctor doc = new com.hospital.backend.model.Doctor();
        doc.setFullName("Dr. Invalid Phone");
        doc.setUsername("dr_inv_phone");
        doc.setPassword("pass123");
        doc.setDeptId(1);
        doc.setPhone("810661928t");

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> adminController.createDoctor(doc, request)
        );
        assertTrue(ex.getMessage().contains("Phone number must be exactly 10 numeric digits"));
    }

    @Test
    @DisplayName("Register patient with invalid phone '810661928t' throws IllegalArgumentException")
    void testPatientInvalidPhoneRejected() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(
                AuthController.SESSION_USER_KEY,
                new UserSession(1L, "recep", "receptionist", "Receptionist User")
        );

        com.hospital.backend.model.Patient patient = new com.hospital.backend.model.Patient();
        patient.setFullName("Invalid Phone Patient");
        patient.setPhone("810661928t");

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> receptionistController.registerPatient(patient, request)
        );
        assertTrue(ex.getMessage().contains("Phone number must be exactly 10 numeric digits"));
    }

    @Test
    @DisplayName("ValidationHelper accepts valid 10-digit phone and rejects non-numeric or short/long inputs")
    void testValidationHelperPhone() {
        assertDoesNotThrow(() -> com.hospital.backend.util.ValidationHelper.validatePhone("9876543210"));
        assertDoesNotThrow(() -> com.hospital.backend.util.ValidationHelper.validatePhone(null));
        assertDoesNotThrow(() -> com.hospital.backend.util.ValidationHelper.validatePhone(""));

        assertThrows(IllegalArgumentException.class, () -> com.hospital.backend.util.ValidationHelper.validatePhone("810661928t"));
        assertThrows(IllegalArgumentException.class, () -> com.hospital.backend.util.ValidationHelper.validatePhone("12345"));
        assertThrows(IllegalArgumentException.class, () -> com.hospital.backend.util.ValidationHelper.validatePhone("123456789012"));
        assertThrows(IllegalArgumentException.class, () -> com.hospital.backend.util.ValidationHelper.validateFullName("A"));
    }

    @Autowired
    private com.hospital.backend.controller.SearchController searchController;

    @Test
    @DisplayName("GET /api/search finds doctors and patients by keyword or ID")
    void testUniversalSearch() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(
                AuthController.SESSION_USER_KEY,
                new UserSession(1L, "admin", "admin", "System Administrator")
        );

        // Search all
        ResponseEntity<java.util.List<java.util.Map<String, Object>>> allRes = searchController.search("all", "", request);
        assertEquals(HttpStatus.OK, allRes.getStatusCode());
        assertNotNull(allRes.getBody());

        // Search specifically for doctor
        ResponseEntity<java.util.List<java.util.Map<String, Object>>> docRes = searchController.search("doctor", "sharma", request);
        assertEquals(HttpStatus.OK, docRes.getStatusCode());
        assertNotNull(docRes.getBody());

        // Search specifically for patient
        ResponseEntity<java.util.List<java.util.Map<String, Object>>> patRes = searchController.search("patient", "1", request);
        assertEquals(HttpStatus.OK, patRes.getStatusCode());
        assertNotNull(patRes.getBody());
    }
}
