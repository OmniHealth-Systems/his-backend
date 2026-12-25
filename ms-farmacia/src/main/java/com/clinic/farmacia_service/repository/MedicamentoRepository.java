package com.clinic.farmacia_service.repository;

import com.clinic.farmacia_service.domain.Medicamento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MedicamentoRepository extends JpaRepository<Medicamento, Long> {
    Optional<Medicamento> findByCodigo(String codigo);
    List<Medicamento> findByActivoTrue();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medicamento m where m.id = :id")
    Optional<Medicamento> buscarParaMovimiento(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select m from Medicamento m
            where m.activo = true and (lower(m.codigo) = lower(:referencia) or lower(m.nombre) = lower(:referencia))
            order by m.id
            """)
    List<Medicamento> buscarActivosParaReceta(@Param("referencia") String referencia);
}
