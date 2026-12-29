package com.cabinet.rdv.web;

import com.cabinet.rdv.dto.Dtos.LoginResponse;
import com.cabinet.rdv.dto.Dtos.RegisterRequest;
import com.cabinet.rdv.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final RegistrationService registration;

    /** Inscription d'un patient : le compte est créé et la personne est directement connectée. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse register(@Valid @RequestBody RegisterRequest r) {
        return registration.register(r);
    }
}
