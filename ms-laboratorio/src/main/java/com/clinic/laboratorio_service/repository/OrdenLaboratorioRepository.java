package com.clinic.laboratorio_service.repository;

import com.clinic.laboratorio_service.domain.OrdenLaboratorio;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrdenLaboratorioRepository extends JpaRepository<OrdenLaboratorio, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select orden from OrdenLaboratorio orden where orden.id = :id")
    Optional<OrdenLaboratorio> findForUpdate(@Param("id") Long id);

    List<OrdenLaboratorio> findByPacienteIdOrderByFechaOrdenDesc(Long pacienteId);
    List<OrdenLaboratorio> findByDoctorIdOrderByFechaOrdenDesc(Long doctorId);
    List<OrdenLaboratorio> findByEstadoOrderByFechaOrdenDesc(OrdenLaboratorio.EstadoOrden estado);
    List<OrdenLaboratorio> findByConsultaId(Long consultaId);
}
