package com.cabinet.rdv.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Règles de la réservation en ligne par les patients. */
@ConfigurationProperties(prefix = "app.booking")
public record BookingProperties(boolean autoConfirm, int cancelMinHours, int maxActivePerPatient,
                                int maxDaysAhead, int minLeadMinutes) {
}
