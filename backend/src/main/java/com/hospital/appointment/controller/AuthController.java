package com.hospital.appointment.controller;

import com.hospital.appointment.dto.Dtos.AuthResponse;
import com.hospital.appointment.dto.Dtos.LoginRequest;
import com.hospital.appointment.dto.Dtos.RegisterRequest;
import com.hospital.appointment.model.User;
import com.hospital.appointment.repository.UserRepository;
import com.hospital.appointment.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository userRepository, BCryptPasswordEncoder encoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.encoder = encoder;
        this.jwtUtil = jwtUtil;
    }

    // Patients register themselves. Doctors and admins are created by the admin.
    @PostMapping("/register")
    public AuthResponse register(@RequestBody RegisterRequest req) {
        if (isBlank(req.name()) || isBlank(req.email()) || isBlank(req.password())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name, email and password are required");
        }
        if (req.password().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This email is already registered");
        }

        String phone = req.phone() == null ? "" : req.phone().trim();
        if (phone.length() != 10 || !phone.chars().allMatch(Character::isDigit)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid 10 digit phone number");
        }

        User newUser = new User(req.name().trim(), email, encoder.encode(req.password()), "PATIENT");
        newUser.setPhone(phone);
        User user = userRepository.save(newUser);
        return new AuthResponse(jwtUtil.createToken(user), user.getId(), user.getName(), user.getRole());
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest req) {
        if (isBlank(req.email()) || isBlank(req.password())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email and password are required");
        }
        User user = userRepository.findByEmail(req.email().trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid email or password"));

        if (!encoder.matches(req.password(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid email or password");
        }
        return new AuthResponse(jwtUtil.createToken(user), user.getId(), user.getName(), user.getRole());
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
