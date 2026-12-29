package com.cabinet.rdv.notification;

import com.cabinet.rdv.config.NotificationProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock JavaMailSender mailSender;
    @Mock ObjectProvider<JavaMailSender> mailProvider;
    @Mock SmsSender sms;

    NotificationService service;

    @BeforeEach
    void setUp() {
        NotificationProperties props = new NotificationProperties("Cabinet test", true, "no-reply@test.tn", "log",
                "+216", new NotificationProperties.Twilio("", "", ""));
        lenient().when(mailProvider.getIfAvailable()).thenReturn(mailSender);
        service = new NotificationService(props, mailProvider, sms);
    }

    private Notice notice(String email, String phone) {
        return new Notice("Mohamed Gharbi", email, phone, "Dr. Ben Salah", LocalDateTime.of(2027, 1, 5, 9, 0));
    }

    @Test
    void sendsAnEmailAndAnSmsWithTheAppointmentDetails() throws Exception {
        boolean done = service.sendReminder(notice("m@example.com", "20 111 222"));

        assertThat(done).isTrue();
        var captor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("m@example.com");
        assertThat(captor.getValue().getText()).contains("Dr. Ben Salah").contains("mardi 5 janvier 2027");
        verify(sms).send(eq("+21620111222"), contains("Dr. Ben Salah"));
    }

    @Test
    void succeedsWhenOneChannelFailsButTheOtherWorks() throws Exception {
        doThrow(new IllegalStateException("panne SMS")).when(sms).send(any(), any());

        assertThat(service.sendReminder(notice("m@example.com", "20 111 222"))).isTrue();
    }

    @Test
    void reportsFailureWhenEveryChannelFails() throws Exception {
        doThrow(new IllegalStateException("panne SMS")).when(sms).send(any(), any());
        doThrow(new IllegalStateException("panne SMTP")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThat(service.sendReminder(notice("m@example.com", "20 111 222"))).isFalse();
    }

    @Test
    void treatsAPatientWithoutAnyContactAsDone() {
        assertThat(service.sendReminder(notice(null, null))).isTrue();
        verifyNoInteractions(mailSender, sms);
    }
}
