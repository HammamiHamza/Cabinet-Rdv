package com.cabinet.rdv.web;

import com.cabinet.rdv.config.AgendaProperties;
import com.cabinet.rdv.dto.Dtos.AgendaConfigDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agenda")
@RequiredArgsConstructor
public class AgendaController {

    private final AgendaProperties agenda;

    @GetMapping("/config")
    public AgendaConfigDto config() {
        return new AgendaConfigDto(agenda.startHour(), agenda.endHour(), agenda.slotMinutes(), agenda.workingDays());
    }
}
