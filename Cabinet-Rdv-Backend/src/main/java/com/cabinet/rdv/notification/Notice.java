package com.cabinet.rdv.notification;

import com.cabinet.rdv.domain.Appointment;
import com.cabinet.rdv.domain.Patient;

import java.time.LocalDateTime;

/** Données nécessaires à un message, détachées de la base pour pouvoir l'envoyer en tâche de fond. */
public record Notice(String patientName, String email, String phone, String doctorName, LocalDateTime start) {

    public static Notice from(Appointment a) {
        Patient p = a.getPatient();
        return new Notice(p.getFirstName() + " " + p.getLastName(), p.getEmail(), p.getPhone(),
                a.getDoctor().getFullName(), a.getStartTime());
    }
}
