package com.clinic.turnos_service.repository;

import com.clinic.turnos_service.domain.Turno;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TurnoRepository extends JpaRepository<Turno, Long> {
    List<Turno> findByDoctorIdAndEstado(Long doctorId, Turno.EstadoTurno estado);
    List<Turno> findByDoctorIdAndFechaHoraInicioBetween(Long doctorId, LocalDateTime inicio, LocalDateTime fin);
    List<Turno> findBySedeIdAndEstado(Long sedeId, Turno.EstadoTurno estado);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select turno from Turno turno where turno.id = :id")
    Optional<Turno> buscarPorIdParaActualizar(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select turno from Turno turno where turno.citaId = :citaId")
    Optional<Turno> buscarPorCitaParaActualizar(@Param("citaId") Long citaId);
}
