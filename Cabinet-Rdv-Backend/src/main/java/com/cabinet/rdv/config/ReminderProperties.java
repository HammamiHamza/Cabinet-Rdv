package com.cabinet.rdv.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.reminders")
public record ReminderProperties(boolean enabled, int hoursBefore) {
}
