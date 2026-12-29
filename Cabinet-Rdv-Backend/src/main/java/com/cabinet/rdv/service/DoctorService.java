package com.cabinet.rdv.service;

import com.cabinet.rdv.domain.Doctor;
import com.cabinet.rdv.domain.Role;
import com.cabinet.rdv.domain.User;
import com.cabinet.rdv.dto.Dtos.DoctorDto;
import com.cabinet.rdv.dto.Dtos.DoctorRequest;
import com.cabinet.rdv.repo.DoctorRepository;
import com.cabinet.rdv.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private final DoctorRepository doctors;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<DoctorDto> list() {
        return doctors.findAll(Sort.by("fullName")).stream().map(DoctorDto::from).toList();
    }

    /** Crée un médecin et, si un e-mail est fourni, son compte de connexion. */
    @Transactional
    public DoctorDto create(DoctorRequest r) {
        boolean withAccount = r.accountEmail() != null && !r.accountEmail().isBlank();
        if (withAccount) {
            if (r.accountPassword() == null || r.accountPassword().length() < 8) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Le mot de passe du compte doit contenir au moins 8 caractères.");
            }
            if (users.existsByEmailIgnoreCase(r.accountEmail())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Un compte existe déjà avec cet e-mail.");
            }
        }
        Doctor d = new Doctor();
        fill(d, r);
        d.setActive(r.active() == null || r.active());
        doctors.save(d);

        if (withAccount) {
            User u = new User();
            u.setEmail(r.accountEmail().trim());
            u.setPasswordHash(encoder.encode(r.accountPassword()));
            u.setFullName(d.getFullName());
            u.setRole(Role.DOCTOR);
            u.setDoctor(d);
            users.save(u);
        }
        return DoctorDto.from(d);
    }

    @Transactional
    public DoctorDto update(Long id, DoctorRequest r) {
        Doctor d = doctors.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Médecin introuvable"));
        fill(d, r);
        if (r.active() != null) {
            d.setActive(r.active());
        }
        return DoctorDto.from(doctors.save(d));
    }

    private void fill(Doctor d, DoctorRequest r) {
        d.setFullName(r.fullName().trim());
        d.setSpecialty(r.specialty() == null || r.specialty().isBlank() ? null : r.specialty().trim());
    }
}
