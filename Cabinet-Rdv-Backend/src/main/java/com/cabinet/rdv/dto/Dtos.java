package com.cabinet.rdv.dto;

import com.cabinet.rdv.domain.Appointment;
import com.cabinet.rdv.domain.AppointmentStatus;
import com.cabinet.rdv.domain.Doctor;
import com.cabinet.rdv.domain.Role;
import com.cabinet.rdv.domain.TimeOff;
import jakarta.validation.constraints.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    // ---- authentification
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record LoginResponse(String token, String fullName, Role role, Long doctorId) {}

    public record RegisterRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            @NotBlank String phone,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password) {}

    // ---- patients
    public record PatientRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            @NotBlank String phone,
            @Email String email,
            @Past LocalDate birthDate,
            String address,
            @Size(max = 1000) String notes) {}

    // ---- médecins
    public record DoctorRequest(
            @NotBlank String fullName,
            String specialty,
            Boolean active,
            @Email String accountEmail,
            @Size(max = 72) String accountPassword) {}

    public record DoctorDto(Long id, String fullName, String specialty, boolean active) {
        public static DoctorDto from(Doctor d) {
            return new DoctorDto(d.getId(), d.getFullName(), d.getSpecialty(), d.isActive());
        }
    }

    // ---- congés
    public record TimeOffRequest(
            @NotNull Long doctorId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @Size(max = 200) String reason) {}

    public record TimeOffDto(Long id, Long doctorId, String doctorName, LocalDate startDate, LocalDate endDate,
                             String reason) {
        public static TimeOffDto from(TimeOff t) {
            return new TimeOffDto(t.getId(), t.getDoctor().getId(), t.getDoctor().getFullName(),
                    t.getStartDate(), t.getEndDate(), t.getReason());
        }
    }

    // ---- rendez-vous
    public record AppointmentRequest(
            @NotNull Long patientId,
            @NotNull Long doctorId,
            @NotNull LocalDateTime startTime,
            @Min(5) @Max(240) Integer durationMinutes,
            @Size(max = 200) String reason,
            @Size(max = 1000) String notes,
            AppointmentStatus status) {}

    public record StatusRequest(@NotNull AppointmentStatus status) {}

    public record AppointmentDto(Long id, Long patientId, String patientName, Long doctorId, String doctorName,
                                 LocalDateTime startTime, LocalDateTime endTime, AppointmentStatus status,
                                 String reason, String notes, LocalDateTime reminderSentAt) {
        public static AppointmentDto from(Appointment a) {
            return new AppointmentDto(a.getId(), a.getPatient().getId(),
                    a.getPatient().getFirstName() + " " + a.getPatient().getLastName(),
                    a.getDoctor().getId(), a.getDoctor().getFullName(),
                    a.getStartTime(), a.getEndTime(), a.getStatus(), a.getReason(), a.getNotes(),
                    a.getReminderSentAt());
        }
    }

    // ---- espace patient
    public record PortalBookingRequest(
            @NotNull Long doctorId,
            @NotNull LocalDateTime startTime,
            @Size(max = 200) String reason) {}

    public record PortalAppointmentDto(Long id, String doctorName, LocalDateTime startTime, LocalDateTime endTime,
                                       AppointmentStatus status, String reason, boolean cancellable) {}

    // ---- agenda et tableau de bord
    public record AgendaConfigDto(int startHour, int endHour, int slotMinutes, List<DayOfWeek> workingDays) {}

    public record DashboardDto(long todayAppointments, long weekAppointments, long pending,
                               long totalPatients, List<AppointmentDto> upcoming) {}
}
