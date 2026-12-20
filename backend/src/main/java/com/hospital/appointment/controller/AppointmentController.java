package com.hospital.appointment.controller;

import com.hospital.appointment.dto.Dtos.AppointmentResponse;
import com.hospital.appointment.dto.Dtos.BookingRequest;
import com.hospital.appointment.dto.Dtos.RescheduleRequest;
import com.hospital.appointment.model.Appointment;
import com.hospital.appointment.model.Doctor;
import com.hospital.appointment.model.User;
import com.hospital.appointment.repository.AppointmentRepository;
import com.hospital.appointment.repository.DoctorRepository;
import com.hospital.appointment.repository.UserRepository;
import com.hospital.appointment.security.Access;
import com.hospital.appointment.security.Slots;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    public AppointmentController(AppointmentRepository appointmentRepository,
                                 DoctorRepository doctorRepository,
                                 UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
    }

    // ---------------------------------------------------------------- book

    // Patient books an appointment
    @PostMapping
    public AppointmentResponse book(@RequestBody BookingRequest req, HttpServletRequest request) {
        Access.require(request, "PATIENT");

        if (req.doctorId() == null || req.date() == null || req.time() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doctor, date and time are required");
        }
        checkSlot(req.date(), req.time());

        Doctor doctor = doctorRepository.findById(req.doctorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        if (!doctor.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This doctor is not available right now");
        }

        Long patientId = Access.userId(request);
        checkSlotFree(doctor.getId(), patientId, req.date(), req.time());

        User patient = userRepository.findById(patientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        Appointment a = new Appointment();
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setDate(req.date());
        a.setTime(req.time());
        a.setReason(cleanReason(req.reason()));
        a.setStatus("BOOKED");
        return toResponse(appointmentRepository.save(a));
    }

    // ---------------------------------------------------------------- lists

    // Upcoming appointments: patient sees own, doctor sees own, admin sees all
    @GetMapping("/my")
    public List<AppointmentResponse> upcoming(HttpServletRequest request) {
        List<AppointmentResponse> result = new ArrayList<>();
        for (Appointment a : forCurrentUser(request)) {
            if (isUpcoming(a)) {
                result.add(toResponse(a));
            }
        }
        return result;
    }

    // Past appointments (history), newest first
    @GetMapping("/history")
    public List<AppointmentResponse> history(HttpServletRequest request) {
        List<AppointmentResponse> result = new ArrayList<>();
        for (Appointment a : forCurrentUser(request)) {
            if (!isUpcoming(a)) {
                result.add(toResponse(a));
            }
        }
        Collections.reverse(result);
        return result;
    }

    // ---------------------------------------------------------------- change

    // Cancel: the patient who booked it, the doctor it is with, or the admin (before it starts)
    @PutMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable("id") Long id, HttpServletRequest request) {
        Appointment a = find(id);
        Long userId = Access.userId(request);
        String role = Access.role(request);

        boolean isOwnerPatient = "PATIENT".equals(role) && a.getPatient().getId().equals(userId);
        boolean isOwnerDoctor = "DOCTOR".equals(role) && a.getDoctor().getUser().getId().equals(userId);
        if (!isOwnerPatient && !isOwnerDoctor && !"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot cancel this appointment");
        }
        if (!"BOOKED".equals(a.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only booked appointments can be cancelled");
        }
        if (!startOf(a).isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This appointment has already started");
        }
        checkPatientWindow(role, a);

        a.setStatus("CANCELLED");
        return toResponse(appointmentRepository.save(a));
    }

    // Patient moves own appointment to another date or time (same doctor)
    @PutMapping("/{id}/reschedule")
    public AppointmentResponse reschedule(@PathVariable("id") Long id,
                                          @RequestBody RescheduleRequest req,
                                          HttpServletRequest request) {
        Access.require(request, "PATIENT");
        Appointment a = find(id);

        if (!a.getPatient().getId().equals(Access.userId(request))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your appointment");
        }
        if (!"BOOKED".equals(a.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only booked appointments can be rescheduled");
        }
        if (!startOf(a).isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This appointment has already started");
        }
        checkPatientWindow("PATIENT", a);
        if (req.date() == null || req.time() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date and time are required");
        }
        if (!a.getDoctor().isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This doctor is not available right now");
        }
        if (req.date().equals(a.getDate()) && req.time().equals(a.getTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose a different date or time");
        }

        checkSlot(req.date(), req.time());
        checkSlotFree(a.getDoctor().getId(), a.getPatient().getId(), req.date(), req.time());

        a.setDate(req.date());
        a.setTime(req.time());
        return toResponse(appointmentRepository.save(a));
    }

    // Doctor marks an appointment as completed (after it has started)
    @PutMapping("/{id}/complete")
    public AppointmentResponse complete(@PathVariable("id") Long id, HttpServletRequest request) {
        Access.require(request, "DOCTOR");
        Appointment a = find(id);

        if (!a.getDoctor().getUser().getId().equals(Access.userId(request))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This appointment is not with you");
        }
        if (!"BOOKED".equals(a.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only booked appointments can be completed");
        }
        if (startOf(a).isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "You can mark it completed once the appointment time has started");
        }

        a.setStatus("COMPLETED");
        return toResponse(appointmentRepository.save(a));
    }

    // ---------------------------------------------------------------- helpers

    private List<Appointment> forCurrentUser(HttpServletRequest request) {
        String role = Access.role(request);
        Long userId = Access.userId(request);

        if ("PATIENT".equals(role)) {
            return appointmentRepository.findByPatientIdOrderByDateAscTimeAsc(userId);
        }
        if ("DOCTOR".equals(role)) {
            Doctor doctor = doctorRepository.findByUserId(userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor profile not found"));
            return appointmentRepository.findByDoctorIdOrderByDateAscTimeAsc(doctor.getId());
        }
        return appointmentRepository.findAllByOrderByDateAscTimeAsc();
    }

    // The date and time must be a real slot, not in the past and within the allowed days
    private void checkSlot(LocalDate date, String time) {
        if (!Slots.TIMES.contains(time)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid time slot");
        }
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot book a date in the past");
        }
        if (date.isAfter(today.plusDays(Slots.MAX_DAYS_AHEAD))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "You can book only up to " + Slots.MAX_DAYS_AHEAD + " days ahead");
        }
        if (!LocalDateTime.of(date, LocalTime.parse(time)).isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That time has already passed");
        }
    }

    // Double booking checks: the doctor's slot and the patient's own time
    private void checkSlotFree(Long doctorId, Long patientId, LocalDate date, String time) {
        if (appointmentRepository.existsByDoctorIdAndDateAndTimeAndStatusNot(doctorId, date, time, "CANCELLED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This slot is already booked, please choose another");
        }
        if (appointmentRepository.existsByPatientIdAndDateAndTimeAndStatusNot(patientId, date, time, "CANCELLED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have an appointment at this date and time");
        }
    }

    private String cleanReason(String reason) {
        if (reason == null) {
            return null;
        }
        String r = reason.trim();
        if (r.isEmpty()) {
            return null;
        }
        if (r.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reason is too long (maximum 255 characters)");
        }
        return r;
    }

    private LocalDateTime startOf(Appointment a) {
        return LocalDateTime.of(a.getDate(), LocalTime.parse(a.getTime()));
    }

    // An appointment is over one hour after its start time (each slot is one hour)
    private boolean isUpcoming(Appointment a) {
        return Slots.isUpcoming(a); // still booked and the one hour slot is not over
    }

    // Patients can cancel or reschedule online only up to 2 hours before the appointment
    private void checkPatientWindow(String role, Appointment a) {
        if ("PATIENT".equals(role)
                && !startOf(a).minusHours(Slots.CANCEL_BEFORE_HOURS).isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "You can cancel or reschedule only up to " + Slots.CANCEL_BEFORE_HOURS
                            + " hours before the appointment. Please call the hospital.");
        }
    }

    private Appointment find(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    }

    private AppointmentResponse toResponse(Appointment a) {
        return new AppointmentResponse(
                a.getId(),
                a.getDoctor().getId(),
                a.getPatient().getName(),
                a.getPatient().getPhone(),
                a.getDoctor().getUser().getName(),
                a.getDoctor().getDepartment().getName(),
                a.getDate(),
                a.getTime(),
                a.getReason(),
                a.getStatus());
    }
}
