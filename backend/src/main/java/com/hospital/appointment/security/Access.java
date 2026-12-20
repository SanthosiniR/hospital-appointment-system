package com.hospital.appointment.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Small helper for role-based access control. */
public class Access {

    public static Long userId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    public static String role(HttpServletRequest request) {
        return (String) request.getAttribute("role");
    }

    /** Allows the request only if the logged-in user has one of the given roles. */
    public static void require(HttpServletRequest request, String... allowedRoles) {
        String role = role(request);
        for (String allowed : allowedRoles) {
            if (allowed.equals(role)) {
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to do this");
    }
}
