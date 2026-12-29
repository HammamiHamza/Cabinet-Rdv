package com.cabinet.rdv.service;

import com.cabinet.rdv.config.AgendaProperties;
import com.cabinet.rdv.config.BookingProperties;
import com.cabinet.rdv.domain.Appointment;
import com.cabinet.rdv.domain.AppointmentStatus;
import com.cabinet.rdv.domain.Doctor;
import com.cabinet.rdv.domain.Patient;
import com.cabinet.rdv.dto.Dtos.AppointmentDto;
import com.cabinet.rdv.dto.Dtos.AppointmentRequest;
import com.cabinet.rdv.dto.Dtos.PortalAppointmentDto;
import com.cabinet.rdv.dto.Dtos.PortalBookingRequest;
import com.cabinet.rdv.notification.NotificationService;
import com.cabinet.rdv.notification.NotificationService.Kind;
import com.cabinet.rdv.notification.Notice;
import com.cabinet.rdv.repo.AppointmentRepository;
import com.cabinet.rdv.repo.DoctorRepository;
import com.cabinet.rdv.repo.PatientRepository;
import com.cabinet.rdv.repo.TimeOffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static com.cabinet.rdv.domain.AppointmentStatus.*;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final List<AppointmentStatus> ACTIVE = List.of(PENDING, CONFIRMED);

    private final AppointmentRepository appointments;
    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final TimeOffRepository timeOff;
    private final AgendaProperties agenda;
    private final BookingProperties booking;
    private final NotificationService notifier;
    private final Clock clock;

    // ------------------------------------------------------------------ côté cabinet

    @Transactional(readOnly = true)
    public List<AppointmentDto> list(LocalDateTime from, LocalDateTime to, Long doctorId) {
        List<Appointment> found = doctorId == null
                ? appointments.findByStartTimeBetweenOrderByStartTime(from, to)
                : appointments.findByDoctorIdAndStartTimeBetweenOrderByStartTime(doctorId, from, to);
        return found.stream().map(AppointmentDto::from).toList();
    }

    @Transactional
    public AppointmentDto create(AppointmentRequest r) {
        Appointment a = new Appointment();
        apply(a, r, true);
        Appointment saved = appointments.save(a);
        notifyChange(saved, null);
        return AppointmentDto.from(saved);
    }

    @Transactional
    public AppointmentDto update(Long id, AppointmentRequest r) {
        Appointment a = find(id);
        AppointmentStatus before = a.getStatus();
        apply(a, r, false);
        Appointment saved = appointments.save(a);
        notifyChange(saved, before);
        return AppointmentDto.from(saved);
    }

    @Transactional
    public AppointmentDto updateStatus(Long id, AppointmentStatus status) {
        Appointment a = find(id);
        AppointmentStatus before = a.getStatus();
        if (before == CANCELLED && status != CANCELLED
                && appointments.countOverlapping(a.getDoctor().getId(), a.getStartTime(), a.getEndTime(), a.getId()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ce créneau a été réservé entre-temps : impossible de réactiver ce rendez-vous.");
        }
        a.setStatus(status);
        Appointment saved = appointments.save(a);
        notifyChange(saved, before);
        return AppointmentDto.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        appointments.delete(find(id));
    }

    /** Créneaux libres d'un médecin pour une journée (début de chaque créneau). */
    @Transactional(readOnly = true)
    public List<LocalDateTime> availability(Long doctorId, LocalDate date) {
        Doctor doctor = doctor(doctorId);
        List<LocalDateTime> free = new ArrayList<>();
        if (!agenda.workingDays().contains(date.getDayOfWeek()) || onLeave(doctor, date)) {
            return free;
        }
        List<Appointment> busy = appointments
                .findByDoctorIdAndStartTimeBetweenOrderByStartTime(doctorId, date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream().filter(a -> a.getStatus() != CANCELLED).toList();

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime t = date.atTime(agenda.startHour(), 0);
        LocalDateTime close = date.atTime(agenda.endHour(), 0);
        while (!t.plusMinutes(agenda.slotMinutes()).isAfter(close)) {
            LocalDateTime start = t;
            LocalDateTime end = t.plusMinutes(agenda.slotMinutes());
            boolean taken = busy.stream().anyMatch(a -> a.getStartTime().isBefore(end) && a.getEndTime().isAfter(start));
            if (!taken && start.isAfter(now)) {
                free.add(start);
            }
            t = end;
        }
        return free;
    }

    // ------------------------------------------------------------------ côté patient

    /** Créneaux proposés en ligne : mêmes règles, plus délai minimum et horizon de réservation. */
    @Transactional(readOnly = true)
    public List<LocalDateTime> portalAvailability(Long doctorId, LocalDate date) {
        Doctor doctor = doctor(doctorId);
        LocalDateTime now = LocalDateTime.now(clock);
        if (!doctor.isActive() || date.isAfter(now.toLocalDate().plusDays(booking.maxDaysAhead()))) {
            return List.of();
        }
        LocalDateTime earliest = now.plusMinutes(booking.minLeadMinutes());
        return availability(doctorId, date).stream().filter(s -> !s.isBefore(earliest)).toList();
    }

    @Transactional
    public PortalAppointmentDto bookForPatient(Long patientId, PortalBookingRequest r) {
        Doctor doctor = doctor(r.doctorId());
        if (!doctor.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce médecin ne prend plus de rendez-vous.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime start = r.startTime().truncatedTo(ChronoUnit.MINUTES);

        if (start.isBefore(now.plusMinutes(booking.minLeadMinutes()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ce créneau est trop proche : réservez au moins %d minutes à l'avance.".formatted(booking.minLeadMinutes()));
        }
        if (start.isAfter(now.plusDays(booking.maxDaysAhead()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Vous ne pouvez pas réserver à plus de %d jours.".formatted(booking.maxDaysAhead()));
        }
        long upcoming = appointments.countByPatientIdAndStatusInAndStartTimeAfter(patientId, ACTIVE, now);
        if (upcoming >= booking.maxActivePerPatient()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vous avez déjà %d rendez-vous à venir. Annulez-en un avant d'en réserver un autre.".formatted(upcoming));
        }
        if (!availability(doctor.getId(), start.toLocalDate()).contains(start)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce créneau n'est plus disponible.");
        }

        AppointmentDto created = create(new AppointmentRequest(patientId, doctor.getId(), start, null,
                r.reason(), null, booking.autoConfirm() ? CONFIRMED : PENDING));
        return toPortal(created.id(), created.doctorName(), created.startTime(), created.endTime(),
                created.status(), created.reason());
    }

    @Transactional(readOnly = true)
    public List<PortalAppointmentDto> listForPatient(Long patientId) {
        return appointments.findByPatientIdOrderByStartTimeDesc(patientId).stream()
                .map(a -> toPortal(a.getId(), a.getDoctor().getFullName(), a.getStartTime(), a.getEndTime(),
                        a.getStatus(), a.getReason()))
                .toList();
    }

    @Transactional
    public PortalAppointmentDto cancelByPatient(Long patientId, Long appointmentId) {
        Appointment a = find(appointmentId);
        if (!a.getPatient().getId().equals(patientId)) {
            // Même réponse que pour un rendez-vous inexistant : on ne révèle rien sur les autres patients.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable");
        }
        if (!ACTIVE.contains(a.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce rendez-vous ne peut plus être annulé.");
        }
        if (!canCancel(a.getStartTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "L'annulation en ligne est impossible moins de %d h avant le rendez-vous : merci d'appeler le cabinet."
                            .formatted(booking.cancelMinHours()));
        }
        AppointmentStatus before = a.getStatus();
        a.setStatus(CANCELLED);
        Appointment saved = appointments.save(a);
        notifyChange(saved, before);
        return toPortal(saved.getId(), saved.getDoctor().getFullName(), saved.getStartTime(), saved.getEndTime(),
                saved.getStatus(), saved.getReason());
    }

    // ------------------------------------------------------------------ interne

    private PortalAppointmentDto toPortal(Long id, String doctorName, LocalDateTime start, LocalDateTime end,
                                          AppointmentStatus status, String reason) {
        return new PortalAppointmentDto(id, doctorName, start, end, status, reason,
                ACTIVE.contains(status) && canCancel(start));
    }

    private boolean canCancel(LocalDateTime start) {
        return !start.isBefore(LocalDateTime.now(clock).plusHours(booking.cancelMinHours()));
    }

    private void notifyChange(Appointment a, AppointmentStatus before) {
        if (a.getStatus() == before) {
            return;
        }
        if (a.getStatus() == CONFIRMED) {
            notifier.sendStatusNotice(Kind.CONFIRMATION, Notice.from(a));
        } else if (a.getStatus() == CANCELLED && before != null) {
            notifier.sendStatusNotice(Kind.CANCELLATION, Notice.from(a));
        }
    }

    private Appointment find(Long id) {
        return appointments.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable"));
    }

    private Doctor doctor(Long id) {
        return doctors.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Médecin introuvable"));
    }

    private boolean onLeave(Doctor d, LocalDate date) {
        return timeOff.existsByDoctorIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(d.getId(), date, date);
    }

    private void apply(Appointment a, AppointmentRequest r, boolean isNew) {
        Patient p = patients.findById(r.patientId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient introuvable"));
        Doctor d = doctor(r.doctorId());
        if (isNew && !d.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce médecin n'est plus actif.");
        }

        int duration = r.durationMinutes() == null ? agenda.slotMinutes() : r.durationMinutes();
        LocalDateTime start = r.startTime().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime end = start.plusMinutes(duration);
        AppointmentStatus status = r.status() != null ? r.status()
                : (a.getStatus() != null ? a.getStatus() : PENDING);

        validateSlot(d, start, end, isNew);

        if (status != CANCELLED) {
            long excludeId = a.getId() == null ? -1L : a.getId();
            if (appointments.countOverlapping(d.getId(), start, end, excludeId) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ce créneau est déjà occupé par un autre rendez-vous.");
            }
        }

        if (!start.equals(a.getStartTime())) {
            a.setReminderSentAt(null);   // nouvelle heure : le rappel doit être renvoyé
        }
        a.setPatient(p);
        a.setDoctor(d);
        a.setStartTime(start);
        a.setEndTime(end);
        a.setStatus(status);
        a.setReason(r.reason());
        a.setNotes(r.notes());
    }

    private void validateSlot(Doctor d, LocalDateTime start, LocalDateTime end, boolean isNew) {
        if (isNew && start.isBefore(LocalDateTime.now(clock))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Impossible de créer un rendez-vous dans le passé.");
        }
        if (!agenda.workingDays().contains(start.getDayOfWeek())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le cabinet est fermé ce jour-là.");
        }
        boolean sameDay = end.toLocalDate().equals(start.toLocalDate());
        boolean afterOpening = !start.toLocalTime().isBefore(LocalTime.of(agenda.startHour(), 0));
        boolean beforeClosing = sameDay && !end.toLocalTime().isAfter(LocalTime.of(agenda.endHour(), 0));
        if (!afterOpening || !beforeClosing) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le rendez-vous doit se dérouler entre %dh et %dh.".formatted(agenda.startHour(), agenda.endHour()));
        }
        if (onLeave(d, start.toLocalDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le médecin est en congé ce jour-là.");
        }
    }
}
