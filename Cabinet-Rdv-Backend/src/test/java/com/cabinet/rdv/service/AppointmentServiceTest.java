package com.cabinet.rdv.service;

import com.cabinet.rdv.domain.AppointmentStatus;
import com.cabinet.rdv.domain.Doctor;
import com.cabinet.rdv.domain.Patient;
import com.cabinet.rdv.domain.TimeOff;
import com.cabinet.rdv.dto.Dtos.AppointmentDto;
import com.cabinet.rdv.dto.Dtos.AppointmentRequest;
import com.cabinet.rdv.dto.Dtos.PortalBookingRequest;
import com.cabinet.rdv.repo.DoctorRepository;
import com.cabinet.rdv.repo.PatientRepository;
import com.cabinet.rdv.repo.TimeOffRepository;
import com.cabinet.rdv.support.TestClockConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestClockConfig.class)
@Transactional
class AppointmentServiceTest {

    // "Aujourd'hui" est le lundi 4 janvier 2027 à 07h00 (voir TestClockConfig).
    private static final LocalDate TUESDAY = LocalDate.of(2027, 1, 5);
    private static final LocalDate SATURDAY = LocalDate.of(2027, 1, 9);

    @Autowired AppointmentService service;
    @Autowired DoctorRepository doctors;
    @Autowired PatientRepository patients;
    @Autowired TimeOffRepository timeOff;

    Doctor ben;
    Doctor karray;
    Patient patient;

    @BeforeEach
    void setUp() {
        ben = doctors.save(doctor("Dr. Ben Salah"));
        karray = doctors.save(doctor("Dr. Karray"));
        Patient p = new Patient();
        p.setFirstName("Mohamed");
        p.setLastName("Gharbi");
        p.setPhone("20 111 222");
        patient = patients.save(p);
    }

    @Test
    void createsAnAppointmentInAFreeSlot() {
        AppointmentDto dto = service.create(request(ben, TUESDAY.atTime(9, 0)));

        assertThat(dto.id()).isNotNull();
        assertThat(dto.endTime()).isEqualTo(TUESDAY.atTime(9, 30));
        assertThat(dto.status()).isEqualTo(AppointmentStatus.PENDING);
        assertThat(dto.doctorName()).isEqualTo("Dr. Ben Salah");
    }

    @Test
    void rejectsAnOverlapForTheSameDoctor() {
        service.create(request(ben, TUESDAY.atTime(9, 0)));

        assertThatThrownBy(() -> service.create(request(ben, TUESDAY.atTime(9, 15))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("occupé");
    }

    @Test
    void allowsTheSameSlotForAnotherDoctor() {
        service.create(request(ben, TUESDAY.atTime(9, 0)));

        AppointmentDto other = service.create(request(karray, TUESDAY.atTime(9, 0)));

        assertThat(other.doctorName()).isEqualTo("Dr. Karray");
    }

    @Test
    void rejectsAnAppointmentInThePast() {
        assertThatThrownBy(() -> service.create(request(ben, LocalDateTime.of(2027, 1, 4, 6, 0))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("passé");
    }

    @Test
    void rejectsAClosedDay() {
        assertThatThrownBy(() -> service.create(request(ben, SATURDAY.atTime(9, 0))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("fermé");
    }

    @Test
    void rejectsAnAppointmentThatEndsAfterClosing() {
        assertThatThrownBy(() -> service.create(request(ben, TUESDAY.atTime(17, 45))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("entre 8h et 18h");
    }

    @Test
    void rejectsADayWhenTheDoctorIsOnLeave() {
        leave(ben, TUESDAY, TUESDAY.plusDays(1));

        assertThatThrownBy(() -> service.create(request(ben, TUESDAY.atTime(9, 0))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("congé");
        // L'autre médecin n'est pas concerné.
        assertThat(service.create(request(karray, TUESDAY.atTime(9, 0))).id()).isNotNull();
    }

    @Test
    void availabilityExcludesBookedAndLeaveSlots() {
        service.create(request(ben, TUESDAY.atTime(9, 0)));

        List<LocalDateTime> free = service.availability(ben.getId(), TUESDAY);

        assertThat(free).hasSize(19).doesNotContain(TUESDAY.atTime(9, 0)).contains(TUESDAY.atTime(8, 0));
        assertThat(service.availability(ben.getId(), SATURDAY)).isEmpty();

        leave(ben, TUESDAY, TUESDAY);
        assertThat(service.availability(ben.getId(), TUESDAY)).isEmpty();
    }

    @Test
    void aCancelledAppointmentFreesItsSlot() {
        AppointmentDto first = service.create(request(ben, TUESDAY.atTime(9, 0)));
        service.updateStatus(first.id(), AppointmentStatus.CANCELLED);

        assertThat(service.create(request(ben, TUESDAY.atTime(9, 0))).id()).isNotEqualTo(first.id());
    }

    @Test
    void aCancelledAppointmentCannotBeReactivatedOnATakenSlot() {
        AppointmentDto first = service.create(request(ben, TUESDAY.atTime(9, 0)));
        service.updateStatus(first.id(), AppointmentStatus.CANCELLED);
        service.create(request(ben, TUESDAY.atTime(9, 0)));

        assertThatThrownBy(() -> service.updateStatus(first.id(), AppointmentStatus.CONFIRMED))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("réservé entre-temps");
    }

    // ------------------------------------------------------------ réservation en ligne

    @Test
    void aPatientBooksOnlineAndWaitsForConfirmation() {
        var booked = service.bookForPatient(patient.getId(),
                new PortalBookingRequest(ben.getId(), TUESDAY.atTime(10, 0), "Toux"));

        assertThat(booked.status()).isEqualTo(AppointmentStatus.PENDING);
        assertThat(booked.cancellable()).isTrue();
        assertThat(service.listForPatient(patient.getId())).hasSize(1);
    }

    @Test
    void onlineBookingRefusesASlotThatIsNotOffered() {
        // 07h30 le même jour : à moins de 60 minutes de l'heure actuelle (07h00).
        assertThatThrownBy(() -> service.bookForPatient(patient.getId(),
                new PortalBookingRequest(ben.getId(), LocalDateTime.of(2027, 1, 4, 7, 30), null)))
                .isInstanceOf(ResponseStatusException.class);
        // Créneau déjà pris.
        service.create(request(ben, TUESDAY.atTime(10, 0)));
        assertThatThrownBy(() -> service.bookForPatient(patient.getId(),
                new PortalBookingRequest(ben.getId(), TUESDAY.atTime(10, 0), null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("plus disponible");
    }

    @Test
    void onlineBookingIsLimitedPerPatient() {
        for (int i = 0; i < 3; i++) {
            service.bookForPatient(patient.getId(),
                    new PortalBookingRequest(ben.getId(), TUESDAY.atTime(9 + i, 0), null));
        }
        assertThatThrownBy(() -> service.bookForPatient(patient.getId(),
                new PortalBookingRequest(ben.getId(), TUESDAY.atTime(14, 0), null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("3 rendez-vous à venir");
    }

    @Test
    void aPatientCannotCancelAtTheLastMinuteNorSomeoneElsesAppointment() {
        // 08h30 le lundi, soit 1 h 30 avant : sous le délai minimum de 2 h.
        AppointmentDto soon = service.create(request(ben, LocalDateTime.of(2027, 1, 4, 8, 30)));
        assertThatThrownBy(() -> service.cancelByPatient(patient.getId(), soon.id()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("moins de 2 h");

        AppointmentDto later = service.create(request(ben, TUESDAY.atTime(11, 0)));
        assertThatThrownBy(() -> service.cancelByPatient(patient.getId() + 999, later.id()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("introuvable");

        assertThat(service.cancelByPatient(patient.getId(), later.id()).status())
                .isEqualTo(AppointmentStatus.CANCELLED);
    }

    // ------------------------------------------------------------ outils

    private AppointmentRequest request(Doctor doctor, LocalDateTime start) {
        return new AppointmentRequest(patient.getId(), doctor.getId(), start, null, "Consultation", null, null);
    }

    private Doctor doctor(String name) {
        Doctor d = new Doctor();
        d.setFullName(name);
        return d;
    }

    private void leave(Doctor doctor, LocalDate from, LocalDate to) {
        TimeOff t = new TimeOff();
        t.setDoctor(doctor);
        t.setStartDate(from);
        t.setEndDate(to);
        timeOff.save(t);
    }
}
