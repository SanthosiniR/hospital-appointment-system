package com.hospital.appointment.dto;

import java.time.LocalDate;

/** Small classes (records) that describe what the API receives and sends. */
public class Dtos {

    public record RegisterRequest(String name, String email, String password, String phone) {}

    public record LoginRequest(String email, String password) {}

    public record AuthResponse(String token, Long userId, String name, String role) {}

    public record ChangePasswordRequest(String oldPassword, String newPassword) {}

    public record DepartmentRequest(String name) {}

    public record DoctorRequest(String name, String email, String password, Long departmentId) {}

    public record DoctorResponse(Long id, String name, String email, Long departmentId,
                                 String departmentName, boolean active) {}

    public record SlotResponse(String time, boolean available) {}

    public record BookingRequest(Long doctorId, LocalDate date, String time, String reason) {}

    public record RescheduleRequest(LocalDate date, String time) {}

    public record AppointmentResponse(Long id, Long doctorId, String patientName, String patientPhone,
                                      String doctorName, String department, LocalDate date, String time,
                                      String reason, String status) {}

    public record StatsResponse(long totalDoctors, long availableDoctors, long totalPatients,
                                long upcomingAppointments, long todaysAppointments) {}
}
