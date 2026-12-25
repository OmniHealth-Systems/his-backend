package com.clinic.farmacia_service.service;

import com.clinic.farmacia_service.DTO.MedicamentoDTO;
import com.clinic.farmacia_service.DTO.MovimientoStockDTO;
import com.clinic.farmacia_service.domain.Medicamento;
import com.clinic.farmacia_service.domain.MovimientoInventario;
import com.clinic.farmacia_service.event.RecetaEmitidaEvent;
import com.clinic.farmacia_service.repository.MedicamentoRepository;
import com.clinic.farmacia_service.repository.MovimientoInventarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FarmaciaService {

    private final MedicamentoRepository medicamentoRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public List<MedicamentoDTO> listarMedicamentos() {
        return medicamentoRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public MedicamentoDTO obtenerPorId(Long id) {
        Medicamento m = medicamentoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Medicamento no encontrado con ID: " + id));
        return mapToDTO(m);
    }

    @Transactional
    public MedicamentoDTO crearMedicamento(MedicamentoDTO dto) {
        Medicamento m = Medicamento.builder()
                .codigo(dto.getCodigo())
                .nombre(dto.getNombre())
                .principioActivo(dto.getPrincipioActivo())
                .presentacion(dto.getPresentacion())
                .stockActual(dto.getStockActual())
                .stockMinimo(dto.getStockMinimo())
                .precioUnitario(dto.getPrecioUnitario())
                .lote(dto.getLote())
                .fechaVencimiento(dto.getFechaVencimiento())
                .activo(dto.getActivo() != null ? dto.getActivo() : true)
                .build();

        Medicamento saved = medicamentoRepository.save(m);

        // Registro de movimiento inicial si stock > 0
        if (saved.getStockActual() > 0) {
            MovimientoInventario mov = MovimientoInventario.builder()
                    .medicamento(saved)
                    .tipo(MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA)
                    .cantidad(saved.getStockActual())
                    .stockPrevio(0)
                    .stockPosterior(saved.getStockActual())
                    .motivo("Stock inicial de inventario")
                    .fechaMovimiento(LocalDateTime.now())
                    .build();
            movimientoRepository.save(mov);
        }

        return mapToDTO(saved);
    }

    @Transactional
    public MedicamentoDTO registrarMovimiento(MovimientoStockDTO dto) {
        Medicamento m = medicamentoRepository.buscarParaMovimiento(dto.getMedicamentoId())
                .orElseThrow(() -> new RuntimeException("Medicamento no encontrado con ID: " + dto.getMedicamentoId()));

        int stockPrevio = m.getStockActual();
        int stockPosterior = stockPrevio;
        MovimientoInventario.TipoMovimiento tipoMov = MovimientoInventario.TipoMovimiento.valueOf(dto.getTipo());

        if (tipoMov == MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA) {
            if ((long) stockPrevio + dto.getCantidad() > Integer.MAX_VALUE) {
                throw new IllegalStateException("El ingreso supera el límite de stock del medicamento");
            }
            stockPosterior += dto.getCantidad();
        } else if (tipoMov == MovimientoInventario.TipoMovimiento.SALIDA_MANUAL || tipoMov == MovimientoInventario.TipoMovimiento.AJUSTE_INVENTARIO) {
            if (stockPrevio < dto.getCantidad()) {
                throw new IllegalStateException("Stock insuficiente. Stock actual: " + stockPrevio);
            }
            stockPosterior -= dto.getCantidad();
        } else {
            throw new IllegalArgumentException("El tipo de movimiento no corresponde a una operación manual");
        }

        m.setStockActual(stockPosterior);
        medicamentoRepository.save(m);

        MovimientoInventario mov = MovimientoInventario.builder()
                .medicamento(m)
                .tipo(tipoMov)
                .cantidad(dto.getCantidad())
                .stockPrevio(stockPrevio)
                .stockPosterior(stockPosterior)
                .motivo(dto.getMotivo())
                .fechaMovimiento(LocalDateTime.now())
                .build();
        movimientoRepository.save(mov);

        return mapToDTO(m);
    }

    @Transactional
    public void deducirStockPorReceta(RecetaEmitidaEvent event) {
        String referencia = event.getMedicamento();
        Integer cantidad = event.getCantidadDeducir();
        if (referencia == null || referencia.isBlank() || cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La receta requiere un medicamento y una cantidad positiva");
        }

        List<Medicamento> encontrados = medicamentoRepository.buscarActivosParaReceta(referencia.trim());
        if (encontrados.isEmpty()) {
            throw new EntityNotFoundException("No se encontró el medicamento de la receta en el inventario");
        }
        if (encontrados.size() != 1) {
            throw new IllegalStateException("La referencia de medicamento de la receta es ambigua");
        }

        Medicamento medicamento = encontrados.getFirst();
        int stockPrevio = medicamento.getStockActual();
        if (stockPrevio < cantidad) {
            throw new IllegalStateException("Stock insuficiente para dispensar la receta");
        }

        int stockPosterior = stockPrevio - cantidad;
        medicamento.setStockActual(stockPosterior);
        medicamentoRepository.save(medicamento);
        movimientoRepository.save(MovimientoInventario.builder()
                .medicamento(medicamento)
                .tipo(MovimientoInventario.TipoMovimiento.DEDUCCION_RECETA_KAFKA)
                .cantidad(cantidad)
                .stockPrevio(stockPrevio)
                .stockPosterior(stockPosterior)
                .motivo("Dispensación automática por receta médica")
                .consultaId(event.getConsultaId())
                .fechaMovimiento(LocalDateTime.now())
                .build());
    }

    private MedicamentoDTO mapToDTO(Medicamento m) {
        return MedicamentoDTO.builder()
                .id(m.getId())
                .codigo(m.getCodigo())
                .nombre(m.getNombre())
                .principioActivo(m.getPrincipioActivo())
                .presentacion(m.getPresentacion())
                .stockActual(m.getStockActual())
                .stockMinimo(m.getStockMinimo())
                .precioUnitario(m.getPrecioUnitario())
                .lote(m.getLote())
                .fechaVencimiento(m.getFechaVencimiento())
                .activo(m.getActivo())
                .build();
    }
}
