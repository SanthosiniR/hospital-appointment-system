package com.hospital.appointment.controller;

import com.hospital.appointment.dto.Dtos.ChangePasswordRequest;
import com.hospital.appointment.model.User;
import com.hospital.appointment.repository.UserRepository;
import com.hospital.appointment.security.Access;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder;

    public UserController(UserRepository userRepository, BCryptPasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.encoder = encoder;
    }

    // Any logged-in user can change their own password
    @PutMapping("/me/password")
    public Map<String, String> changePassword(@RequestBody ChangePasswordRequest req, HttpServletRequest request) {
        User user = userRepository.findById(Access.userId(request))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        if (req.oldPassword() == null || !encoder.matches(req.oldPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is wrong");
        }
        if (req.newPassword() == null || req.newPassword().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be at least 6 characters");
        }

        user.setPassword(encoder.encode(req.newPassword()));
        userRepository.save(user);
        return Map.of("message", "Password changed");
    }
}
