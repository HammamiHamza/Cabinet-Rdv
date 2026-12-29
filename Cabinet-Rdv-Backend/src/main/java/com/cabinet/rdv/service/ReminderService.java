package com.cabinet.rdv.service;

import com.cabinet.rdv.config.ReminderProperties;
import com.cabinet.rdv.domain.Appointment;
import com.cabinet.rdv.notification.Notice;
import com.cabinet.rdv.notification.NotificationService;
import com.cabinet.rdv.repo.AppointmentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Envoie automatiquement un rappel aux patients dont le rendez-vous confirmé approche. */
@Slf4j
@Service
public class ReminderService {

    private final AppointmentRepository appointments;
    private final NotificationService notifier;
    private final ReminderProperties props;
    private final Clock clock;

    public ReminderService(AppointmentRepository appointments, NotificationService notifier,
                           ReminderProperties props, Clock clock) {
        this.appointments = appointments;
        this.notifier = notifier;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(cron = "${app.reminders.cron:0 */10 * * * *}")
    public void scheduledRun() {
        if (!props.enabled()) {
            return;
        }
        int sent = sendDueReminders();
        if (sent > 0) {
            log.info("{} rappel(s) envoyé(s)", sent);
        }
    }

    /** Envoie les rappels dus et renvoie leur nombre. Un rappel n'est jamais envoyé deux fois. */
    @Transactional
    public int sendDueReminders() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Appointment> due = appointments.findDueReminders(now, now.plusHours(props.hoursBefore()));
        int sent = 0;
        for (Appointment a : due) {
            if (notifier.sendReminder(Notice.from(a))) {
                a.setReminderSentAt(now);
                sent++;
            }
        }
        return sent;
    }
}
