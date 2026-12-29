package com.cabinet.rdv.repo;

import com.cabinet.rdv.domain.TimeOff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface TimeOffRepository extends JpaRepository<TimeOff, Long> {

    /** Congés qui recoupent la période [from, to] : début <= to et fin >= from. */
    List<TimeOff> findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDate(LocalDate to, LocalDate from);

    /** Vrai si le médecin a un congé qui recoupe la période [from, to]. */
    boolean existsByDoctorIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(Long doctorId, LocalDate to, LocalDate from);
}
