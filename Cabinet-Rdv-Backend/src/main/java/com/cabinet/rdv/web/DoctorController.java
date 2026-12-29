package com.cabinet.rdv.web;

import com.cabinet.rdv.dto.Dtos.DoctorDto;
import com.cabinet.rdv.dto.Dtos.DoctorRequest;
import com.cabinet.rdv.service.DoctorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService service;

    @GetMapping
    public List<DoctorDto> list() {
        return service.list();
    }

    /** Seuls les médecins gèrent l'équipe : le secrétariat consulte la liste. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('DOCTOR')")
    public DoctorDto create(@Valid @RequestBody DoctorRequest r) {
        return service.create(r);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DOCTOR')")
    public DoctorDto update(@PathVariable Long id, @Valid @RequestBody DoctorRequest r) {
        return service.update(id, r);
    }
}
