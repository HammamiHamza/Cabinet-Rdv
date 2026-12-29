package com.cabinet.rdv.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Horloge figée au lundi 4 janvier 2027 à 07h00 : les tests ne dépendent plus de la date du jour. */
@TestConfiguration
public class TestClockConfig {

    public static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 7, 0);

    @Bean
    @Primary
    Clock testClock() {
        ZoneId zone = ZoneId.systemDefault();
        return Clock.fixed(NOW.atZone(zone).toInstant(), zone);
    }
}
