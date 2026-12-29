package com.cabinet.rdv.service;

import com.cabinet.rdv.domain.Doctor;
import com.cabinet.rdv.domain.AppointmentStatus;
import com.cabinet.rdv.domain.TimeOff;
import com.cabinet.rdv.dto.Dtos.TimeOffDto;
import com.cabinet.rdv.dto.Dtos.TimeOffRequest;
import com.cabinet.rdv.repo.AppointmentRepository;
import com.cabinet.rdv.repo.DoctorRepository;
import com.cabinet.rdv.repo.TimeOffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TimeOffService {

    private final TimeOffRepository timeOff;
    private final DoctorRepository doctors;
    private final AppointmentRepository appointments;
    private final Clock clock;

    /** Congés qui recoupent la période demandée (par défaut : de 30 jours en arrière à 2 ans en avant). */
    @Transactional(readOnly = true)
    public List<TimeOffDto> list(Long doctorId, LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(clock);
        LocalDate f = from != null ? from : today.minusDays(30);
        LocalDate t = to != null ? to : today.plusYears(2);
        return timeOff.findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDate(t, f).stream()
                .filter(x -> doctorId == null || x.getDoctor().getId().equals(doctorId))
                .map(TimeOffDto::from)
                .toList();
    }

    @Transactional
    public TimeOffDto create(TimeOffRequest r) {
        if (r.endDate().isBefore(r.startDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La date de fin doit être postérieure ou égale à la date de début.");
        }
        if (r.endDate().isBefore(LocalDate.now(clock))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce congé est déjà terminé.");
        }
        Doctor doctor = doctors.findById(r.doctorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Médecin introuvable"));

        if (timeOff.existsByDoctorIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                doctor.getId(), r.endDate(), r.startDate())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce médecin a déjà un congé sur cette période.");
        }
        long conflicts = appointments.countByDoctorIdAndStartTimeBetweenAndStatusNot(
                doctor.getId(), r.startDate().atStartOfDay(), r.endDate().plusDays(1).atStartOfDay(),
                AppointmentStatus.CANCELLED);
        if (conflicts > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "%d rendez-vous existent déjà sur cette période : annulez-les ou déplacez-les avant d'enregistrer le congé."
                            .formatted(conflicts));
        }

        TimeOff t = new TimeOff();
        t.setDoctor(doctor);
        t.setStartDate(r.startDate());
        t.setEndDate(r.endDate());
        t.setReason(r.reason() == null || r.reason().isBlank() ? null : r.reason().trim());
        return TimeOffDto.from(timeOff.save(t));
    }

    @Transactional
    public void delete(Long id) {
        TimeOff t = timeOff.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Congé introuvable"));
        timeOff.delete(t);
    }
}
