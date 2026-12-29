package com.cabinet.rdv.web;

import com.cabinet.rdv.domain.User;
import com.cabinet.rdv.dto.Dtos.LoginRequest;
import com.cabinet.rdv.dto.Dtos.LoginResponse;
import com.cabinet.rdv.repo.UserRepository;
import com.cabinet.rdv.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email())
                .filter(u -> encoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "E-mail ou mot de passe incorrect."));
        Long doctorId = user.getDoctor() == null ? null : user.getDoctor().getId();
        return new LoginResponse(jwt.generate(user), user.getFullName(), user.getRole(), doctorId);
    }
}
