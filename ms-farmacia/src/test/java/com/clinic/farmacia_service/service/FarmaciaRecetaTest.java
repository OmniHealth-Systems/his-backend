package com.clinic.farmacia_service.service;

import com.clinic.farmacia_service.domain.Medicamento;
import com.clinic.farmacia_service.domain.MovimientoInventario;
import com.clinic.farmacia_service.event.RecetaEmitidaEvent;
import com.clinic.farmacia_service.repository.MedicamentoRepository;
import com.clinic.farmacia_service.repository.MovimientoInventarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FarmaciaRecetaTest {

    private final MedicamentoRepository medicamentos = mock(MedicamentoRepository.class);
    private final MovimientoInventarioRepository movimientos = mock(MovimientoInventarioRepository.class);
    private final FarmaciaService servicio = new FarmaciaService(medicamentos, movimientos);

    @Test
    void medicamentoDesconocidoNoCreaStockNiMovimiento() {
        when(medicamentos.buscarActivosParaReceta("MED-PRUEBA")).thenReturn(List.of());

        assertThatThrownBy(() -> servicio.deducirStockPorReceta(receta(1)))
                .isInstanceOf(EntityNotFoundException.class);
        verify(medicamentos, never()).save(any());
        verifyNoInteractions(movimientos);
    }

    @Test
    void referenciaAmbiguaNoSeleccionaUnResultadoArbitrario() {
        when(medicamentos.buscarActivosParaReceta("MED-PRUEBA"))
                .thenReturn(List.of(medicamento(1L, 3), medicamento(2L, 4)));

        assertThatThrownBy(() -> servicio.deducirStockPorReceta(receta(1)))
                .isInstanceOf(IllegalStateException.class);
        verify(medicamentos, never()).save(any());
        verifyNoInteractions(movimientos);
    }

    @Test
    void stockInsuficienteConservaSaldoYNoRegistraDispensacionParcial() {
        var medicamento = medicamento(1L, 1);
        when(medicamentos.buscarActivosParaReceta("MED-PRUEBA")).thenReturn(List.of(medicamento));

        assertThatThrownBy(() -> servicio.deducirStockPorReceta(receta(2)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(medicamento.getStockActual()).isEqualTo(1);
        verify(medicamentos, never()).save(any());
        verifyNoInteractions(movimientos);
    }

    @Test
    void movimientoConservaCantidadStockYReferenciaSinCopiarIndicacionesClinicas() {
        var medicamento = medicamento(1L, 5);
        when(medicamentos.buscarActivosParaReceta("MED-PRUEBA")).thenReturn(List.of(medicamento));

        servicio.deducirStockPorReceta(receta(2));

        assertThat(medicamento.getStockActual()).isEqualTo(3);
        var captor = ArgumentCaptor.forClass(MovimientoInventario.class);
        verify(movimientos).save(captor.capture());
        var movimiento = captor.getValue();
        assertThat(movimiento.getConsultaId()).isEqualTo(71L);
        assertThat(movimiento.getCantidad()).isEqualTo(2);
        assertThat(movimiento.getStockPrevio()).isEqualTo(5);
        assertThat(movimiento.getStockPosterior()).isEqualTo(3);
        assertThat(movimiento.getMotivo()).doesNotContain("Información clínica");
    }

    @Test
    void cantidadInvalidaNoTocaElInventario() {
        assertThatThrownBy(() -> servicio.deducirStockPorReceta(receta(0)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(medicamentos, movimientos);
    }

    private static Medicamento medicamento(long id, int stock) {
        return Medicamento.builder().id(id).stockActual(stock).build();
    }

    private static RecetaEmitidaEvent receta(int cantidad) {
        return RecetaEmitidaEvent.builder()
                .medicamento(" MED-PRUEBA ")
                .cantidadDeducir(cantidad)
                .consultaId(71L)
                .indicaciones("Información clínica sintética")
                .build();
    }
}
