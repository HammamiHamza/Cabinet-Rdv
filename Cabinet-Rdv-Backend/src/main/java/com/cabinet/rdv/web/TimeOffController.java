package com.cabinet.rdv.web;

import com.cabinet.rdv.dto.Dtos.TimeOffDto;
import com.cabinet.rdv.dto.Dtos.TimeOffRequest;
import com.cabinet.rdv.service.TimeOffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/time-off")
@RequiredArgsConstructor
public class TimeOffController {

    private final TimeOffService service;

    @GetMapping
    public List<TimeOffDto> list(
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(doctorId, from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TimeOffDto create(@Valid @RequestBody TimeOffRequest r) {
        return service.create(r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
