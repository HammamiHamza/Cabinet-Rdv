package com.cabinet.rdv.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.DayOfWeek;
import java.util.List;

/** Horaires du cabinet (modifiables dans application.yml). */
@ConfigurationProperties(prefix = "app.agenda")
public record AgendaProperties(int startHour, int endHour, int slotMinutes, List<DayOfWeek> workingDays) {
}
