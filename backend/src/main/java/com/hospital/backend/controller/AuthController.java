package com.hospital.backend.controller;

import com.hospital.backend.dao.AuthDao;
import com.hospital.backend.model.LoginRequest;
import com.hospital.backend.model.UserSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

/**
 * Controller handling user login, session validation, and logout for all three roles.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final String SESSION_USER_KEY = "HMS_LOGGED_IN_USER";

    private final AuthDao authDao;

    public AuthController(AuthDao authDao) {
        this.authDao = authDao;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        if (request.getUsername() == null || request.getUsername().isBlank() ||
            request.getPassword() == null || request.getPassword().isBlank() ||
            request.getRole() == null || request.getRole().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("status", "error", "message", "Username, password, and role are required."));
        }

        String role = request.getRole().trim().toLowerCase();
        String username = request.getUsername().trim();
        String password = request.getPassword().trim();

        Optional<UserSession> userOpt = switch (role) {
            case "admin" -> authDao.authenticateAdmin(username, password);
            case "doctor" -> authDao.authenticateDoctor(username, password);
            case "receptionist" -> authDao.authenticateReceptionist(username, password);
            default -> Optional.empty();
        };

        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("status", "error", "message", "Invalid " + role + " username or password."));
        }

        UserSession user = userOpt.get();
        // Bind user to HTTP Session
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(SESSION_USER_KEY, user);

        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "message", "Login successful",
                "user", user
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session == null || session.getAttribute(SESSION_USER_KEY) == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("status", "error", "message", "Not authenticated"));
        }

        UserSession user = (UserSession) session.getAttribute(SESSION_USER_KEY);
        return ResponseEntity.ok(Map.of("status", "ok", "user", user));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Logged out successfully"));
    }
}
