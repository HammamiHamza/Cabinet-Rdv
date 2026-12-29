package com.cabinet.rdv.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Mode par défaut : écrit le SMS dans les journaux, sans rien envoyer (développement et démonstration). */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.notifications", name = "sms-provider", havingValue = "log", matchIfMissing = true)
public class LogSmsSender implements SmsSender {

    @Override
    public void send(String toE164, String message) {
        log.info("[SMS simulé] à {} : {}", toE164, message);
    }
}
