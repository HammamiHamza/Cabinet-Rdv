package com.cabinet.rdv.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notifications")
public record NotificationProperties(String clinicName, boolean emailEnabled, String emailFrom,
                                     String smsProvider, String defaultCountryCode, Twilio twilio) {
    public record Twilio(String accountSid, String authToken, String from) {
    }
}
