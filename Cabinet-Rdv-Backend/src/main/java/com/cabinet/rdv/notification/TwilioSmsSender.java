package com.cabinet.rdv.notification;

import com.cabinet.rdv.config.NotificationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Envoi réel via l'API REST de Twilio (SMS_PROVIDER=twilio). */
@Component
@ConditionalOnProperty(prefix = "app.notifications", name = "sms-provider", havingValue = "twilio")
public class TwilioSmsSender implements SmsSender {

    private final HttpClient http = HttpClient.newHttpClient();
    private final NotificationProperties.Twilio config;

    public TwilioSmsSender(NotificationProperties props) {
        this.config = props.twilio();
    }

    @Override
    public void send(String toE164, String message) throws Exception {
        String url = "https://api.twilio.com/2010-04-01/Accounts/%s/Messages.json".formatted(config.accountSid());
        String form = "To=" + enc(toE164) + "&From=" + enc(config.from()) + "&Body=" + enc(message);
        String credentials = Base64.getEncoder()
                .encodeToString((config.accountSid() + ":" + config.authToken()).getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 300) {
            throw new IllegalStateException("Twilio a répondu avec le code " + response.statusCode());
        }
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
