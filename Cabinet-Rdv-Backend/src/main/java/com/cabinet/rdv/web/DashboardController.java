package com.cabinet.rdv.web;

import com.cabinet.rdv.domain.AppointmentStatus;
import com.cabinet.rdv.domain.Appointment;
import com.cabinet.rdv.dto.Dtos.AppointmentDto;
import com.cabinet.rdv.dto.Dtos.DashboardDto;
import com.cabinet.rdv.repo.AppointmentRepository;
import com.cabinet.rdv.repo.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final AppointmentRepository appointments;
    private final PatientRepository patients;
    private final Clock clock;

    /** Chiffres du cabinet, ou d'un seul médecin si doctorId est fourni. */
    @GetMapping
    public DashboardDto get(@RequestParam(required = false) Long doctorId) {
        LocalDate today = LocalDate.now(clock);
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDateTime now = LocalDateTime.now(clock);
        List<AppointmentStatus> open = List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);

        long todayCount;
        long weekCount;
        long pending;
        List<Appointment> upcoming;
        if (doctorId == null) {
            todayCount = appointments.countByStartTimeBetweenAndStatusNot(
                    today.atStartOfDay(), today.plusDays(1).atStartOfDay(), AppointmentStatus.CANCELLED);
            weekCount = appointments.countByStartTimeBetweenAndStatusNot(
                    monday.atStartOfDay(), monday.plusDays(7).atStartOfDay(), AppointmentStatus.CANCELLED);
            pending = appointments.countByStatusAndStartTimeAfter(AppointmentStatus.PENDING, now);
            upcoming = appointments.findTop6ByStartTimeAfterAndStatusInOrderByStartTime(now, open);
        } else {
            todayCount = appointments.countByDoctorIdAndStartTimeBetweenAndStatusNot(
                    doctorId, today.atStartOfDay(), today.plusDays(1).atStartOfDay(), AppointmentStatus.CANCELLED);
            weekCount = appointments.countByDoctorIdAndStartTimeBetweenAndStatusNot(
                    doctorId, monday.atStartOfDay(), monday.plusDays(7).atStartOfDay(), AppointmentStatus.CANCELLED);
            pending = appointments.countByDoctorIdAndStatusAndStartTimeAfter(doctorId, AppointmentStatus.PENDING, now);
            upcoming = appointments.findTop6ByDoctorIdAndStartTimeAfterAndStatusInOrderByStartTime(doctorId, now, open);
        }
        return new DashboardDto(todayCount, weekCount, pending, patients.count(),
                upcoming.stream().map(AppointmentDto::from).toList());
    }
}
