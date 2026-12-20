package com.hospital.appointment.controller;

import com.hospital.appointment.dto.Dtos.StatsResponse;
import com.hospital.appointment.model.Appointment;
import com.hospital.appointment.model.Doctor;
import com.hospital.appointment.repository.AppointmentRepository;
import com.hospital.appointment.repository.DoctorRepository;
import com.hospital.appointment.repository.UserRepository;
import com.hospital.appointment.security.Access;
import com.hospital.appointment.security.Slots;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public AdminController(UserRepository userRepository, DoctorRepository doctorRepository,
                           AppointmentRepository appointmentRepository) {
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    // Numbers shown on the admin dashboard
    @GetMapping("/stats")
    public StatsResponse stats(HttpServletRequest request) {
        Access.require(request, "ADMIN");

        long totalDoctors = doctorRepository.count();
        long availableDoctors = 0;
        for (Doctor d : doctorRepository.findAll()) {
            if (d.isActive()) {
                availableDoctors++;
            }
        }

        long patients = userRepository.countByRole("PATIENT");

        long upcoming = 0;
        long today = 0;
        LocalDate todayDate = LocalDate.now();
        for (Appointment a : appointmentRepository.findAll()) {
            if (Slots.isUpcoming(a)) {
                upcoming++;
                if (a.getDate().equals(todayDate)) {
                    today++;
                }
            }
        }

        return new StatsResponse(totalDoctors, availableDoctors, patients, upcoming, today);
    }
}
