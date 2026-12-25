package com.clinic.logistica_service.repository;

import com.clinic.logistica_service.domain.InsumoHospitalario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InsumoRepository extends JpaRepository<InsumoHospitalario, Long> {
    List<InsumoHospitalario> findBySedeId(Long sedeId);
    List<InsumoHospitalario> findByCategoria(InsumoHospitalario.CategoriaInsumo categoria);
    Optional<InsumoHospitalario> findByCodigoBarras(String codigoBarras);
    @Query("select insumo from InsumoHospitalario insumo where insumo.stockActual <= insumo.stockMinimo")
    List<InsumoHospitalario> findConStockMinimo();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select insumo from InsumoHospitalario insumo where insumo.id = :id")
    Optional<InsumoHospitalario> buscarParaMovimiento(@Param("id") Long id);
}
