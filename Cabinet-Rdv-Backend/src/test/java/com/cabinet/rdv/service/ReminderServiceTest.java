package com.cabinet.rdv.service;

import com.cabinet.rdv.config.ReminderProperties;
import com.cabinet.rdv.domain.Appointment;
import com.cabinet.rdv.domain.Doctor;
import com.cabinet.rdv.domain.Patient;
import com.cabinet.rdv.notification.Notice;
import com.cabinet.rdv.notification.NotificationService;
import com.cabinet.rdv.repo.AppointmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 7, 0);

    @Mock AppointmentRepository appointments;
    @Mock NotificationService notifier;

    Clock clock;
    Appointment due;

    @BeforeEach
    void setUp() {
        ZoneId zone = ZoneId.systemDefault();
        clock = Clock.fixed(NOW.atZone(zone).toInstant(), zone);

        Patient p = new Patient();
        p.setFirstName("Mohamed");
        p.setLastName("Gharbi");
        p.setPhone("20 111 222");
        Doctor d = new Doctor();
        d.setFullName("Dr. Ben Salah");
        due = new Appointment();
        due.setPatient(p);
        due.setDoctor(d);
        due.setStartTime(NOW.plusHours(20));
    }

    private ReminderService service(boolean enabled) {
        return new ReminderService(appointments, notifier, new ReminderProperties(enabled, 24), clock);
    }

    @Test
    void sendsDueRemindersAndMarksThemAsSent() {
        when(appointments.findDueReminders(NOW, NOW.plusHours(24))).thenReturn(List.of(due));
        when(notifier.sendReminder(any(Notice.class))).thenReturn(true);

        int sent = service(true).sendDueReminders();

        assertThat(sent).isEqualTo(1);
        assertThat(due.getReminderSentAt()).isEqualTo(NOW);
        verify(notifier).sendReminder(any(Notice.class));
    }

    @Test
    void keepsTheReminderPendingWhenSendingFails() {
        when(appointments.findDueReminders(NOW, NOW.plusHours(24))).thenReturn(List.of(due));
        when(notifier.sendReminder(any(Notice.class))).thenReturn(false);

        int sent = service(true).sendDueReminders();

        assertThat(sent).isZero();
        assertThat(due.getReminderSentAt()).isNull();   // sera retenté au prochain passage
    }

    @Test
    void doesNothingWhenThereIsNothingDue() {
        when(appointments.findDueReminders(NOW, NOW.plusHours(24))).thenReturn(List.of());

        assertThat(service(true).sendDueReminders()).isZero();
        verifyNoInteractions(notifier);
    }

    @Test
    void theScheduledJobDoesNothingWhenRemindersAreDisabled() {
        service(false).scheduledRun();

        verifyNoInteractions(appointments, notifier);
    }
}
