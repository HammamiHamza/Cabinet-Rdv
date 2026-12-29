package com.cabinet.rdv.config;

import com.cabinet.rdv.domain.*;
import com.cabinet.rdv.repo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/** Données de démonstration, créées uniquement si la base est vide (et jamais pendant les tests). */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final DoctorRepository doctors;
    private final PatientRepository patients;
    private final AppointmentRepository appointments;
    private final TimeOffRepository timeOff;
    private final PasswordEncoder encoder;
    private final AgendaProperties agenda;
    private final Clock clock;

    @Override
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        Doctor ben = doctors.save(doctor("Dr. Amine Ben Salah", "Médecine générale"));
        Doctor karray = doctors.save(doctor("Dr. Salma Karray", "Pédiatrie"));

        users.save(user("medecin@cabinet.tn", "Medecin123!", ben.getFullName(), Role.DOCTOR, ben, null));
        users.save(user("salma@cabinet.tn", "Medecin123!", karray.getFullName(), Role.DOCTOR, karray, null));
        users.save(user("secretaire@cabinet.tn", "Secretaire123!", "Sonia Trabelsi", Role.SECRETARY, null, null));

        Patient p1 = patients.save(patient("Mohamed", "Gharbi", "20 111 222", "m.gharbi@example.com", LocalDate.of(1985, 3, 12)));
        Patient p2 = patients.save(patient("Leïla", "Mansouri", "22 333 444", "leila.m@example.com", LocalDate.of(1992, 7, 28)));
        Patient p3 = patients.save(patient("Karim", "Jlassi", "50 555 666", null, LocalDate.of(1978, 11, 2)));
        users.save(user("patient@example.tn", "Patient123!", "Mohamed Gharbi", Role.PATIENT, null, p1));

        LocalDate day = LocalDate.now(clock).plusDays(1);
        while (!agenda.workingDays().contains(day.getDayOfWeek())) {
            day = day.plusDays(1);
        }
        appointments.save(appointment(p1, ben, day, 9, 0, AppointmentStatus.CONFIRMED, "Contrôle annuel"));
        appointments.save(appointment(p2, ben, day, 10, 30, AppointmentStatus.PENDING, "Première consultation"));
        appointments.save(appointment(p3, karray, day, 14, 0, AppointmentStatus.PENDING, "Suivi tension"));

        TimeOff leave = new TimeOff();
        leave.setDoctor(karray);
        leave.setStartDate(day.plusDays(14));
        leave.setEndDate(day.plusDays(16));
        leave.setReason("Congé annuel");
        timeOff.save(leave);
    }

    private Doctor doctor(String name, String specialty) {
        Doctor d = new Doctor();
        d.setFullName(name);
        d.setSpecialty(specialty);
        return d;
    }

    private User user(String email, String password, String fullName, Role role, Doctor doctor, Patient patient) {
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setFullName(fullName);
        u.setRole(role);
        u.setDoctor(doctor);
        u.setPatient(patient);
        return u;
    }

    private Patient patient(String first, String last, String phone, String email, LocalDate birth) {
        Patient p = new Patient();
        p.setFirstName(first);
        p.setLastName(last);
        p.setPhone(phone);
        p.setEmail(email);
        p.setBirthDate(birth);
        return p;
    }

    private Appointment appointment(Patient p, Doctor d, LocalDate day, int hour, int minute,
                                    AppointmentStatus status, String reason) {
        Appointment a = new Appointment();
        a.setPatient(p);
        a.setDoctor(d);
        a.setStartTime(day.atTime(hour, minute));
        a.setEndTime(day.atTime(hour, minute).plusMinutes(agenda.slotMinutes()));
        a.setStatus(status);
        a.setReason(reason);
        return a;
    }
}
