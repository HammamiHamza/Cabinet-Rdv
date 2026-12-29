package com.cabinet.rdv.web;

import com.cabinet.rdv.domain.Patient;
import com.cabinet.rdv.dto.Dtos.PatientRequest;
import com.cabinet.rdv.repo.AppointmentRepository;
import com.cabinet.rdv.repo.PatientRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientRepository patients;
    private final AppointmentRepository appointments;

    @GetMapping
    public List<Patient> list(@RequestParam(required = false) String q) {
        if (q == null || q.isBlank()) {
            return patients.findAll(Sort.by("lastName", "firstName"));
        }
        return patients.search(q.trim());
    }

    @GetMapping("/{id}")
    public Patient get(@PathVariable Long id) {
        return find(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Patient create(@Valid @RequestBody PatientRequest r) {
        return patients.save(apply(new Patient(), r));
    }

    @PutMapping("/{id}")
    public Patient update(@PathVariable Long id, @Valid @RequestBody PatientRequest r) {
        return patients.save(apply(find(id), r));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        Patient p = find(id);
        if (appointments.existsByPatientId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ce patient a des rendez-vous : supprimez-les ou annulez-les avant de le supprimer.");
        }
        patients.delete(p);
    }

    private Patient find(Long id) {
        return patients.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient introuvable"));
    }

    private Patient apply(Patient p, PatientRequest r) {
        p.setFirstName(r.firstName().trim());
        p.setLastName(r.lastName().trim());
        p.setPhone(r.phone().trim());
        p.setEmail(blankToNull(r.email()));
        p.setBirthDate(r.birthDate());
        p.setAddress(blankToNull(r.address()));
        p.setNotes(blankToNull(r.notes()));
        return p;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
