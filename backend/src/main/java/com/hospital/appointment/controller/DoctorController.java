package com.hospital.appointment.controller;

import com.hospital.appointment.dto.Dtos.DoctorRequest;
import com.hospital.appointment.dto.Dtos.DoctorResponse;
import com.hospital.appointment.dto.Dtos.SlotResponse;
import com.hospital.appointment.model.Appointment;
import com.hospital.appointment.model.Department;
import com.hospital.appointment.model.Doctor;
import com.hospital.appointment.model.User;
import com.hospital.appointment.repository.AppointmentRepository;
import com.hospital.appointment.repository.DepartmentRepository;
import com.hospital.appointment.repository.DoctorRepository;
import com.hospital.appointment.repository.UserRepository;
import com.hospital.appointment.security.Access;
import com.hospital.appointment.security.Slots;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final BCryptPasswordEncoder encoder;

    public DoctorController(DoctorRepository doctorRepository, DepartmentRepository departmentRepository,
                            UserRepository userRepository, AppointmentRepository appointmentRepository,
                            BCryptPasswordEncoder encoder) {
        this.doctorRepository = doctorRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.encoder = encoder;
    }

    // List doctors, optionally only one department: /api/doctors?departmentId=2
    // Patients only see available doctors. The admin sees everyone.
    @GetMapping
    public List<DoctorResponse> getAll(@RequestParam(value = "departmentId", required = false) Long departmentId,
                                       HttpServletRequest request) {
        boolean isAdmin = "ADMIN".equals(Access.role(request));

        List<Doctor> doctors = (departmentId == null)
                ? doctorRepository.findAll()
                : doctorRepository.findByDepartmentId(departmentId);

        List<DoctorResponse> result = new ArrayList<>();
        for (Doctor d : doctors) {
            if (isAdmin || d.isActive()) {
                result.add(toResponse(d));
            }
        }
        return result;
    }

    @GetMapping("/{id}")
    public DoctorResponse getOne(@PathVariable("id") Long id, HttpServletRequest request) {
        Doctor doctor = findDoctor(id);
        checkAvailable(doctor, request);
        return toResponse(doctor);
    }

    // Free and taken time slots of a doctor on a date: /api/doctors/1/slots?date=2026-12-20
    @GetMapping("/{id}/slots")
    public List<SlotResponse> getSlots(@PathVariable("id") Long id,
                                       @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                       HttpServletRequest request) {
        Doctor doctor = findDoctor(id);
        checkAvailable(doctor, request);

        LocalDate today = LocalDate.now();
        if (date.isAfter(today.plusDays(Slots.MAX_DAYS_AHEAD))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "You can book only up to " + Slots.MAX_DAYS_AHEAD + " days ahead");
        }

        List<Appointment> taken = appointmentRepository.findByDoctorIdAndDateAndStatusNot(id, date, "CANCELLED");

        List<SlotResponse> slots = new ArrayList<>();
        for (String time : Slots.TIMES) {
            boolean isTaken = false;
            for (Appointment a : taken) {
                if (a.getTime().equals(time)) {
                    isTaken = true;
                }
            }
            // Slots in the past (earlier days, or earlier times today) cannot be booked
            boolean passed = date.isBefore(today)
                    || (date.equals(today) && !LocalTime.parse(time).isAfter(LocalTime.now()));
            slots.add(new SlotResponse(time, !isTaken && !passed));
        }
        return slots;
    }

    // Admin adds a doctor (creates the login user and the doctor record)
    @PostMapping
    public DoctorResponse add(@RequestBody DoctorRequest req, HttpServletRequest request) {
        Access.require(request, "ADMIN");

        if (isBlank(req.name()) || isBlank(req.email()) || isBlank(req.password()) || req.departmentId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name, email, password and department are required");
        }
        if (req.password().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This email is already registered");
        }
        Department department = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Department not found"));

        User user = userRepository.save(new User(req.name().trim(), email, encoder.encode(req.password()), "DOCTOR"));
        Doctor doctor = doctorRepository.save(new Doctor(user, department));
        return toResponse(doctor);
    }

    // Admin marks a doctor available / not available (for example on leave)
    // /api/doctors/1/active?value=false
    @PutMapping("/{id}/active")
    public DoctorResponse setActive(@PathVariable("id") Long id,
                                    @RequestParam("value") boolean value,
                                    HttpServletRequest request) {
        Access.require(request, "ADMIN");
        Doctor doctor = findDoctor(id);
        doctor.setActive(value);
        return toResponse(doctorRepository.save(doctor));
    }

    // Admin deletes a doctor. Only allowed if the doctor has no appointment records.
    @DeleteMapping("/{id}")
    public void delete(@PathVariable("id") Long id, HttpServletRequest request) {
        Access.require(request, "ADMIN");
        Doctor doctor = findDoctor(id);

        if (appointmentRepository.existsByDoctorId(id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This doctor has appointment records, so it cannot be deleted. Mark the doctor as not available instead.");
        }

        User user = doctor.getUser();
        doctorRepository.delete(doctor);
        userRepository.delete(user);
    }

    private Doctor findDoctor(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
    }

    // Patients cannot open or book a doctor who is not available
    private void checkAvailable(Doctor doctor, HttpServletRequest request) {
        if (!doctor.isActive() && !"ADMIN".equals(Access.role(request))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This doctor is not available right now");
        }
    }

    private DoctorResponse toResponse(Doctor d) {
        return new DoctorResponse(d.getId(), d.getUser().getName(), d.getUser().getEmail(),
                d.getDepartment().getId(), d.getDepartment().getName(), d.isActive());
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
