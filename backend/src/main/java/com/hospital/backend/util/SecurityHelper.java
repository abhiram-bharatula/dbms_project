package com.hospital.backend.util;

import com.hospital.backend.controller.AuthController;
import com.hospital.backend.model.UserSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Utility to verify active session and user roles cleanly in controllers.
 */
public class SecurityHelper {

    public static UserSession requireRole(HttpServletRequest request, String... allowedRoles) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(AuthController.SESSION_USER_KEY) == null) {
            throw new SecurityException("Unauthorized. Please log in to access this feature.");
        }

        UserSession user = (UserSession) session.getAttribute(AuthController.SESSION_USER_KEY);
        for (String role : allowedRoles) {
            if (role.equalsIgnoreCase(user.getRole())) {
                return user;
            }
        }

        throw new SecurityException("Access denied. Your role (" + user.getRole() + ") is not authorized for this action.");
    }
}
