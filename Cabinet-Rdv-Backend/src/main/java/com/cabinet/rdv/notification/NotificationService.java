package com.cabinet.rdv.notification;

import com.cabinet.rdv.config.NotificationProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Envoie les e-mails et SMS destinés aux patients (rappels, confirmations, annulations). */
@Slf4j
@Service
public class NotificationService {

    public enum Kind { CONFIRMATION, CANCELLATION }

    private static final DateTimeFormatter WHEN =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy 'à' HH'h'mm", Locale.FRENCH);

    private final NotificationProperties props;
    private final ObjectProvider<JavaMailSender> mail;
    private final SmsSender sms;

    public NotificationService(NotificationProperties props, ObjectProvider<JavaMailSender> mail, SmsSender sms) {
        this.props = props;
        this.mail = mail;
        this.sms = sms;
    }

    /**
     * Envoie le rappel. Renvoie true si le rappel est traité (au moins un canal a fonctionné, ou le patient n'a
     * aucun moyen de contact), false si tous les envois ont échoué : il sera alors retenté au prochain passage.
     */
    public boolean sendReminder(Notice n) {
        String when = WHEN.format(n.start());
        String body = "Bonjour %s,%n%nNous vous rappelons votre rendez-vous avec %s le %s.%n%nEn cas d'empêchement, merci de nous prévenir au plus tôt.%n%n%s"
                .formatted(n.patientName(), n.doctorName(), when, props.clinicName());
        String smsText = "%s : rappel de votre rendez-vous avec %s le %s.".formatted(props.clinicName(), n.doctorName(), when);
        return deliver(n, "Rappel de votre rendez-vous", body, smsText);
    }

    /** Message de confirmation ou d'annulation, envoyé en tâche de fond pour ne pas ralentir la requête. */
    @Async
    public void sendStatusNotice(Kind kind, Notice n) {
        String when = WHEN.format(n.start());
        if (kind == Kind.CONFIRMATION) {
            deliver(n, "Rendez-vous confirmé",
                    "Bonjour %s,%n%nVotre rendez-vous avec %s le %s est confirmé.%n%n%s"
                            .formatted(n.patientName(), n.doctorName(), when, props.clinicName()),
                    "%s : votre rendez-vous avec %s le %s est confirmé.".formatted(props.clinicName(), n.doctorName(), when));
        } else {
            deliver(n, "Rendez-vous annulé",
                    "Bonjour %s,%n%nVotre rendez-vous avec %s le %s a été annulé. Contactez-nous pour en fixer un nouveau.%n%n%s"
                            .formatted(n.patientName(), n.doctorName(), when, props.clinicName()),
                    "%s : votre rendez-vous avec %s le %s a été annulé.".formatted(props.clinicName(), n.doctorName(), when));
        }
    }

    boolean deliver(Notice n, String subject, String body, String smsText) {
        boolean attempted = false;
        boolean delivered = false;

        JavaMailSender sender = mail.getIfAvailable();
        if (props.emailEnabled() && sender != null && n.email() != null && !n.email().isBlank()) {
            attempted = true;
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(props.emailFrom());
                message.setTo(n.email());
                message.setSubject(subject + " – " + props.clinicName());
                message.setText(body);
                sender.send(message);
                delivered = true;
            } catch (Exception e) {
                log.warn("Échec de l'envoi de l'e-mail à {} : {}", n.email(), e.getMessage());
            }
        }

        String phone = PhoneNumbers.toE164(n.phone(), props.defaultCountryCode());
        if (phone != null) {
            attempted = true;
            try {
                sms.send(phone, smsText);
                delivered = true;
            } catch (Exception e) {
                log.warn("Échec de l'envoi du SMS à {} : {}", phone, e.getMessage());
            }
        }
        return !attempted || delivered;
    }
}
