package com.clinic.cita_service.repository;

import com.clinic.cita_service.domain.DoctorAgendaState;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DoctorAgendaStateRepository extends JpaRepository<DoctorAgendaState, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DoctorAgendaState d WHERE d.doctorId = :doctorId")
    Optional<DoctorAgendaState> findByDoctorIdForUpdate(@Param("doctorId") Long doctorId);
}
