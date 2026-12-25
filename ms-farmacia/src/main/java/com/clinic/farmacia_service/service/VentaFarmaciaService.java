package com.clinic.farmacia_service.service;

import com.clinic.farmacia_service.domain.DetalleVentaFarmacia;
import com.clinic.farmacia_service.domain.Medicamento;
import com.clinic.farmacia_service.domain.MovimientoInventario;
import com.clinic.farmacia_service.domain.VentaFarmacia;
import com.clinic.farmacia_service.repository.MedicamentoRepository;
import com.clinic.farmacia_service.repository.MovimientoInventarioRepository;
import com.clinic.farmacia_service.repository.VentaFarmaciaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class VentaFarmaciaService {

    private final VentaFarmaciaRepository ventaRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public List<VentaFarmacia> listarVentas() {
        return ventaRepository.findAll();
    }

    public VentaFarmacia obtenerPorId(String id) {
        return ventaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Venta no encontrada con ID: " + id));
    }

    @Transactional
    public VentaFarmacia procesarVentaPOS(VentaFarmacia venta, List<DetalleVentaFarmacia> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("La venta debe contener al menos un medicamento");
        }
        for (DetalleVentaFarmacia item : items) {
            validarLinea(item);
        }

        String numVenta = "POS-" + System.currentTimeMillis() % 10000000;
        venta.setNumeroVenta(numVenta);
        if (venta.getEstadoVenta() == null) {
            venta.setEstadoVenta(VentaFarmacia.EstadoVenta.COMPLETADA);
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        List<DetalleVentaFarmacia> detallesProcesados = new ArrayList<>();

        Map<Long, Medicamento> inventario = new HashMap<>();
        List<Long> idsMedicamento = items.stream()
                .map(item -> item.getMedicamento().getId())
                .distinct()
                .sorted()
                .toList();
        for (Long id : idsMedicamento) {
            Medicamento medicamento = medicamentoRepository.buscarParaMovimiento(id)
                    .orElseThrow(() -> new EntityNotFoundException("Medicamento no encontrado: " + id));
            inventario.put(id, medicamento);
        }

        for (DetalleVentaFarmacia item : items) {
            Medicamento med = inventario.get(item.getMedicamento().getId());
            item.setMedicamento(med);

            if (med.getStockActual() < item.getCantidad()) {
                throw new IllegalStateException("Stock insuficiente para '" + med.getNombre() + "'. Solicitado: " + item.getCantidad() + ", Disponible: " + med.getStockActual());
            }

            int stockPrevio = med.getStockActual();
            int stockPosterior = stockPrevio - item.getCantidad();
            med.setStockActual(stockPosterior);
            medicamentoRepository.save(med);

            // Registrar movimiento de auditoría
            MovimientoInventario mov = MovimientoInventario.builder()
                    .medicamento(med)
                    .tipo(MovimientoInventario.TipoMovimiento.VENTA_POS)
                    .cantidad(item.getCantidad())
                    .stockPrevio(stockPrevio)
                    .stockPosterior(stockPosterior)
                    .motivo("Venta POS #" + numVenta)
                    .fechaMovimiento(LocalDateTime.now())
                    .build();
            movimientoRepository.save(mov);

            BigDecimal lineTotal = item.getPrecioUnitario().multiply(BigDecimal.valueOf(item.getCantidad()));
            item.setSubtotal(lineTotal);
            item.setVenta(venta);
            detallesProcesados.add(item);

            subtotal = subtotal.add(lineTotal);
        }

        venta.setSubtotal(subtotal);
        BigDecimal desc = venta.getDescuento() != null ? venta.getDescuento() : BigDecimal.ZERO;
        venta.setTotal(subtotal.subtract(desc));
        venta.setDetalles(detallesProcesados);

        log.info("[ms-farmacia][POS] Venta directa {} registrada por un total de S/ {}", numVenta, venta.getTotal());
        return ventaRepository.save(venta);
    }

    private void validarLinea(DetalleVentaFarmacia item) {
        if (item == null || item.getMedicamento() == null || item.getMedicamento().getId() == null
                || item.getCantidad() == null || item.getCantidad() <= 0) {
            throw new IllegalArgumentException("Cada línea requiere un medicamento y una cantidad positiva");
        }
        if (item.getPrecioUnitario() == null || item.getPrecioUnitario().signum() < 0) {
            throw new IllegalArgumentException("El precio unitario debe ser un importe no negativo");
        }
    }
}
