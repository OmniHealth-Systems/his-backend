package com.clinic.farmacia_service.service;

import com.clinic.farmacia_service.domain.DetalleVentaFarmacia;
import com.clinic.farmacia_service.domain.Medicamento;
import com.clinic.farmacia_service.domain.VentaFarmacia;
import com.clinic.farmacia_service.repository.MedicamentoRepository;
import com.clinic.farmacia_service.repository.MovimientoInventarioRepository;
import com.clinic.farmacia_service.repository.VentaFarmaciaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VentaFarmaciaServiceTest {
    private final MedicamentoRepository medicamentos = mock(MedicamentoRepository.class);
    private final VentaFarmaciaRepository ventas = mock(VentaFarmaciaRepository.class);
    private final MovimientoInventarioRepository movimientos = mock(MovimientoInventarioRepository.class);
    private final VentaFarmaciaService servicio = new VentaFarmaciaService(ventas, medicamentos, movimientos);

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rechazaCantidadInvalidaAntesDeTocarElInventario(int cantidad) {
        assertThatThrownBy(() -> servicio.procesarVentaPOS(new VentaFarmacia(),
                List.of(linea(cantidad, BigDecimal.ONE))))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(ventas, medicamentos, movimientos);
    }

    @Test
    void rechazaPrecioNegativoAntesDeTocarElInventario() {
        assertThatThrownBy(() -> servicio.procesarVentaPOS(new VentaFarmacia(),
                List.of(linea(1, new BigDecimal("-0.01")))))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(ventas, medicamentos, movimientos);
    }

    @Test
    void noRegistraVentaSiFaltaStock() {
        when(medicamentos.buscarParaMovimiento(9L)).thenReturn(Optional.of(Medicamento.builder()
                .id(9L).nombre("Artículo sintético").stockActual(1).build()));
        assertThatThrownBy(() -> servicio.procesarVentaPOS(new VentaFarmacia(),
                List.of(linea(2, BigDecimal.ONE))))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(ventas, movimientos);
    }

    private DetalleVentaFarmacia linea(int cantidad, BigDecimal precio) {
        return DetalleVentaFarmacia.builder()
                .medicamento(Medicamento.builder().id(9L).build())
                .cantidad(cantidad)
                .precioUnitario(precio)
                .build();
    }
}
