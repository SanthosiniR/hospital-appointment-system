package com.hospital.appointment.security;

import com.hospital.appointment.model.Appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Booking rules shared by the controllers. */
public class Slots {

    // The time slots every doctor works (one hour each, lunch break at 1 PM)
    public static final List<String> TIMES =
            List.of("09:00", "10:00", "11:00", "12:00", "14:00", "15:00", "16:00");

    // Patients can book from today up to this many days ahead
    public static final int MAX_DAYS_AHEAD = 7;

    // Patients can cancel or reschedule online only if the appointment is at least this many hours away
    public static final int CANCEL_BEFORE_HOURS = 2;

    // When does the appointment start?
    public static LocalDateTime start(LocalDate date, String time) {
        return LocalDateTime.of(date, LocalTime.parse(time));
    }

    // Upcoming = still booked and the one hour slot is not over yet
    public static boolean isUpcoming(Appointment a) {
        return "BOOKED".equals(a.getStatus())
                && start(a.getDate(), a.getTime()).plusHours(1).isAfter(LocalDateTime.now());
    }
}
