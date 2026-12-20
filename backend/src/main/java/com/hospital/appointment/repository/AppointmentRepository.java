package com.hospital.appointment.repository;

import com.hospital.appointment.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findAllByOrderByDateAscTimeAsc();

    List<Appointment> findByPatientIdOrderByDateAscTimeAsc(Long patientId);

    List<Appointment> findByDoctorIdOrderByDateAscTimeAsc(Long doctorId);

    // All appointments of a doctor on a day that are not cancelled (used to find taken slots)
    List<Appointment> findByDoctorIdAndDateAndStatusNot(Long doctorId, LocalDate date, String status);

    // Does this doctor have any appointment records at all? (used before deleting a doctor)
    boolean existsByDoctorId(Long doctorId);

    // A patient cannot have two appointments at the same date and time
    boolean existsByPatientIdAndDateAndTimeAndStatusNot(Long patientId, LocalDate date, String time, String status);

    // Used to stop double booking of a doctor
    boolean existsByDoctorIdAndDateAndTimeAndStatusNot(Long doctorId, LocalDate date, String time, String status);
}
