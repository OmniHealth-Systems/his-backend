package com.clinic.logistica_service.service;

import com.clinic.logistica_service.domain.InsumoHospitalario;
import com.clinic.logistica_service.domain.MovimientoStock;
import com.clinic.logistica_service.repository.InsumoRepository;
import com.clinic.logistica_service.repository.MovimientoStockRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogisticaService {

    private final InsumoRepository insumoRepository;
    private final MovimientoStockRepository movimientoRepository;

    public List<InsumoHospitalario> listarInsumos() {
        return insumoRepository.findAll();
    }

    public List<InsumoHospitalario> listarPorSede(Long sedeId) {
        return insumoRepository.findBySedeId(sedeId);
    }

    public List<InsumoHospitalario> listarAlertasStockMinimo() {
        return insumoRepository.findConStockMinimo();
    }

    public InsumoHospitalario guardarInsumo(InsumoHospitalario insumo) {
        if (insumo.getId() != null) {
            throw new IllegalArgumentException("El alta de un insumo no admite un identificador existente");
        }
        if (insumo.getStockActual() == null || insumo.getStockActual() < 0
                || insumo.getStockMinimo() == null || insumo.getStockMinimo() < 0) {
            throw new IllegalArgumentException("El stock inicial y el mínimo deben ser no negativos");
        }
        insumo.setFechaUltimaActualizacion(LocalDateTime.now());
        if (insumo.getEstado() == null) {
            insumo.setEstado(InsumoHospitalario.EstadoInsumo.ACTIVO);
        }
        return insumoRepository.save(insumo);
    }

    @Transactional
    public InsumoHospitalario registrarMovimiento(Long insumoId, int cantidad, MovimientoStock.TipoMovimiento tipo,
                                                  String motivo, Long sedeId, Long usuarioId) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser positiva");
        }

        InsumoHospitalario insumo = insumoRepository.buscarParaMovimiento(insumoId)
                .orElseThrow(() -> new EntityNotFoundException("Insumo no encontrado: " + insumoId));

        if (sedeId != null && !sedeId.equals(insumo.getSedeId())) {
            throw new EntityNotFoundException("Insumo no encontrado en la sede indicada: " + insumoId);
        }

        int stockPrevio = insumo.getStockActual();
        long stockCalculado = tipo == MovimientoStock.TipoMovimiento.INGRESO
                ? (long) stockPrevio + cantidad
                : (long) stockPrevio - cantidad;

        if (stockCalculado < 0) {
            throw new IllegalStateException("Stock insuficiente para realizar la salida del insumo.");
        }

        if (stockCalculado > Integer.MAX_VALUE) {
            throw new IllegalStateException("El ingreso supera el límite de stock del insumo.");
        }
        int stockPosterior = (int) stockCalculado;
        insumo.setStockActual(stockPosterior);
        insumo.setFechaUltimaActualizacion(LocalDateTime.now());
        if (stockPosterior == 0 && insumo.getEstado() == InsumoHospitalario.EstadoInsumo.ACTIVO) {
            insumo.setEstado(InsumoHospitalario.EstadoInsumo.AGOTADO);
        } else if (stockPosterior > 0 && insumo.getEstado() == InsumoHospitalario.EstadoInsumo.AGOTADO) {
            insumo.setEstado(InsumoHospitalario.EstadoInsumo.ACTIVO);
        }
        insumoRepository.save(insumo);

        MovimientoStock mov = MovimientoStock.builder()
                .insumo(insumo)
                .tipoMovimiento(tipo)
                .cantidad(cantidad)
                .stockAnterior(stockPrevio)
                .stockPosterior(stockPosterior)
                .motivo(motivo)
                .usuarioResponsableId(usuarioId)
                .fechaMovimiento(LocalDateTime.now())
                .build();
        movimientoRepository.save(mov);

        return insumo;
    }
}
