package com.cabinet.rdv.web;

import com.cabinet.rdv.domain.Patient;
import com.cabinet.rdv.domain.User;
import com.cabinet.rdv.dto.Dtos.DoctorDto;
import com.cabinet.rdv.dto.Dtos.PortalAppointmentDto;
import com.cabinet.rdv.dto.Dtos.PortalBookingRequest;
import com.cabinet.rdv.repo.DoctorRepository;
import com.cabinet.rdv.repo.UserRepository;
import com.cabinet.rdv.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Espace patient : un patient ne voit et ne modifie que ses propres rendez-vous. */
@RestController
@RequestMapping("/api/portal")
@RequiredArgsConstructor
public class PortalController {

    private final UserRepository users;
    private final DoctorRepository doctors;
    private final AppointmentService appointments;

    @GetMapping("/doctors")
    public List<DoctorDto> doctors() {
        return doctors.findByActiveTrueOrderByFullName().stream().map(DoctorDto::from).toList();
    }

    @GetMapping("/availability")
    public List<LocalDateTime> availability(
            @RequestParam Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointments.portalAvailability(doctorId, date);
    }

    @GetMapping("/appointments")
    public List<PortalAppointmentDto> mine(Principal principal) {
        return appointments.listForPatient(patientId(principal));
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public PortalAppointmentDto book(Principal principal, @Valid @RequestBody PortalBookingRequest r) {
        return appointments.bookForPatient(patientId(principal), r);
    }

    @DeleteMapping("/appointments/{id}")
    public PortalAppointmentDto cancel(Principal principal, @PathVariable Long id) {
        return appointments.cancelByPatient(patientId(principal), id);
    }

    private Long patientId(Principal principal) {
        return users.findByEmailIgnoreCase(principal.getName())
                .map(User::getPatient)
                .map(Patient::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte patient introuvable."));
    }
}
