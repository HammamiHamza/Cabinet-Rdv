package com.cabinet.rdv.service;

import com.cabinet.rdv.domain.Patient;
import com.cabinet.rdv.domain.Role;
import com.cabinet.rdv.domain.User;
import com.cabinet.rdv.dto.Dtos.LoginResponse;
import com.cabinet.rdv.dto.Dtos.RegisterRequest;
import com.cabinet.rdv.repo.PatientRepository;
import com.cabinet.rdv.repo.UserRepository;
import com.cabinet.rdv.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Inscription d'un patient depuis l'espace en ligne. */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository users;
    private final PatientRepository patients;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    /**
     * Crée toujours un nouveau dossier patient : on ne rattache jamais l'inscription à un dossier existant
     * sur la seule foi d'une adresse e-mail non vérifiée, ce qui exposerait l'historique d'un autre patient.
     */
    @Transactional
    public LoginResponse register(RegisterRequest r) {
        String email = r.email().trim();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un compte existe déjà avec cet e-mail.");
        }
        Patient p = new Patient();
        p.setFirstName(r.firstName().trim());
        p.setLastName(r.lastName().trim());
        p.setPhone(r.phone().trim());
        p.setEmail(email);
        patients.save(p);

        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(r.password()));
        u.setFullName(p.getFirstName() + " " + p.getLastName());
        u.setRole(Role.PATIENT);
        u.setPatient(p);
        users.save(u);
        return new LoginResponse(jwt.generate(u), u.getFullName(), u.getRole(), null);
    }
}
