package com.cabinet.rdv.notification;

public interface SmsSender {
    /** Envoie un SMS au numéro donné (format international). Lève une exception en cas d'échec. */
    void send(String toE164, String message) throws Exception;
}
