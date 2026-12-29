package com.cabinet.rdv.repo;

import com.cabinet.rdv.domain.Appointment;
import com.cabinet.rdv.domain.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByStartTimeBetweenOrderByStartTime(LocalDateTime from, LocalDateTime to);

    List<Appointment> findByDoctorIdAndStartTimeBetweenOrderByStartTime(Long doctorId, LocalDateTime from, LocalDateTime to);

    List<Appointment> findByPatientIdOrderByStartTimeDesc(Long patientId);

    boolean existsByPatientId(Long patientId);

    boolean existsByDoctorId(Long doctorId);

    long countByStartTimeBetweenAndStatusNot(LocalDateTime from, LocalDateTime to, AppointmentStatus status);

    long countByDoctorIdAndStartTimeBetweenAndStatusNot(Long doctorId, LocalDateTime from, LocalDateTime to,
                                                        AppointmentStatus status);

    long countByStatusAndStartTimeAfter(AppointmentStatus status, LocalDateTime after);

    long countByDoctorIdAndStatusAndStartTimeAfter(Long doctorId, AppointmentStatus status, LocalDateTime after);

    long countByPatientIdAndStatusInAndStartTimeAfter(Long patientId, Collection<AppointmentStatus> statuses,
                                                      LocalDateTime after);

    List<Appointment> findTop6ByStartTimeAfterAndStatusInOrderByStartTime(LocalDateTime after,
                                                                          Collection<AppointmentStatus> statuses);

    List<Appointment> findTop6ByDoctorIdAndStartTimeAfterAndStatusInOrderByStartTime(Long doctorId, LocalDateTime after,
                                                                                     Collection<AppointmentStatus> statuses);

    @Query("""
           select count(a) from Appointment a
           where a.doctor.id = :doctorId
             and a.status <> com.cabinet.rdv.domain.AppointmentStatus.CANCELLED
             and a.startTime < :end and a.endTime > :start
             and a.id <> :excludeId
           """)
    long countOverlapping(@Param("doctorId") Long doctorId,
                          @Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end,
                          @Param("excludeId") Long excludeId);

    @Query("""
           select a from Appointment a
           where a.status = com.cabinet.rdv.domain.AppointmentStatus.CONFIRMED
             and a.reminderSentAt is null
             and a.startTime > :now and a.startTime <= :limit
           order by a.startTime
           """)
    List<Appointment> findDueReminders(@Param("now") LocalDateTime now, @Param("limit") LocalDateTime limit);
}
