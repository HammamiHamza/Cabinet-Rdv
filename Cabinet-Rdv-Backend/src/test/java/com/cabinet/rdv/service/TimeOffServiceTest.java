package com.cabinet.rdv.service;

import com.cabinet.rdv.domain.Doctor;
import com.cabinet.rdv.domain.Patient;
import com.cabinet.rdv.dto.Dtos.AppointmentRequest;
import com.cabinet.rdv.dto.Dtos.TimeOffDto;
import com.cabinet.rdv.dto.Dtos.TimeOffRequest;
import com.cabinet.rdv.repo.DoctorRepository;
import com.cabinet.rdv.repo.PatientRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestClockConfig.class)
@Transactional
class TimeOffServiceTest {

    private static final LocalDate TUESDAY = LocalDate.of(2027, 1, 5);

    @Autowired TimeOffService timeOff;
    @Autowired AppointmentService appointments;
    @Autowired DoctorRepository doctors;
    @Autowired PatientRepository patients;

    Doctor doctor;
    Patient patient;

    @BeforeEach
    void setUp() {
        Doctor d = new Doctor();
        d.setFullName("Dr. Ben Salah");
        doctor = doctors.save(d);
        Patient p = new Patient();
        p.setFirstName("Leïla");
        p.setLastName("Mansouri");
        p.setPhone("22 333 444");
        patient = patients.save(p);
    }

    @Test
    void createsAndListsALeave() {
        TimeOffDto created = timeOff.create(new TimeOffRequest(doctor.getId(), TUESDAY, TUESDAY.plusDays(2), "Congé annuel"));

        assertThat(created.id()).isNotNull();
        assertThat(timeOff.list(doctor.getId(), null, null)).extracting(TimeOffDto::id).contains(created.id());
        assertThat(timeOff.list(doctor.getId() + 999, null, null)).isEmpty();
    }

    @Test
    void rejectsAnEndDateBeforeTheStartDate() {
        assertThatThrownBy(() -> timeOff.create(new TimeOffRequest(doctor.getId(), TUESDAY.plusDays(2), TUESDAY, null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("date de fin");
    }

    @Test
    void rejectsALeaveThatIsAlreadyOver() {
        assertThatThrownBy(() -> timeOff.create(new TimeOffRequest(doctor.getId(),
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5), null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("déjà terminé");
    }

    @Test
    void rejectsOverlappingLeaves() {
        timeOff.create(new TimeOffRequest(doctor.getId(), TUESDAY, TUESDAY.plusDays(3), null));

        assertThatThrownBy(() -> timeOff.create(new TimeOffRequest(doctor.getId(), TUESDAY.plusDays(2), TUESDAY.plusDays(5), null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("déjà un congé");
    }

    @Test
    void rejectsALeaveOverExistingAppointments() {
        appointments.create(new AppointmentRequest(patient.getId(), doctor.getId(), TUESDAY.atTime(9, 0), null, null, null, null));

        assertThatThrownBy(() -> timeOff.create(new TimeOffRequest(doctor.getId(), TUESDAY, TUESDAY, null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("1 rendez-vous");
    }

    @Test
    void deletesALeave() {
        TimeOffDto created = timeOff.create(new TimeOffRequest(doctor.getId(), TUESDAY, TUESDAY, null));

        timeOff.delete(created.id());

        assertThat(timeOff.list(doctor.getId(), null, null)).isEmpty();
        assertThatThrownBy(() -> timeOff.delete(created.id())).isInstanceOf(ResponseStatusException.class);
    }
}
