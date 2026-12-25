package com.clinic.laboratorio_service.service;

import com.clinic.laboratorio_service.DTO.ResultadoLaboratorioDTO;
import com.clinic.laboratorio_service.domain.DetalleOrden;
import com.clinic.laboratorio_service.domain.OrdenLaboratorio;
import com.clinic.laboratorio_service.repository.ExamenCatalogoRepository;
import com.clinic.laboratorio_service.repository.OrdenLaboratorioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LaboratorioServiceTest {
    private final OrdenLaboratorioRepository ordenes = mock(OrdenLaboratorioRepository.class);
    private final LaboratorioService servicio = new LaboratorioService(mock(ExamenCatalogoRepository.class), ordenes);

    @ParameterizedTest
    @EnumSource(value = OrdenLaboratorio.EstadoOrden.class, names = {"ENTREGADA", "CANCELADA"})
    void conservaElEstadoYResultadoDeUnaOrdenCerrada(OrdenLaboratorio.EstadoOrden estado) {
        var detalle = DetalleOrden.builder().id(70L).resultado("Resultado original").build();
        var orden = OrdenLaboratorio.builder().id(12L).estado(estado).detalles(List.of(detalle)).build();
        when(ordenes.findForUpdate(12L)).thenReturn(Optional.of(orden));

        assertThatThrownBy(() -> servicio.registrarResultadoDetalle(12L, 70L, resultado()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(orden.getEstado()).isEqualTo(estado);
        assertThat(detalle.getResultado()).isEqualTo("Resultado original");
        verify(ordenes, never()).save(any());
    }

    @Test
    void noBuscaUnDetalleFueraDeLaOrdenIndicada() {
        var detalle = DetalleOrden.builder().id(70L).build();
        var orden = OrdenLaboratorio.builder()
                .id(12L).estado(OrdenLaboratorio.EstadoOrden.PENDIENTE).detalles(List.of(detalle)).build();
        when(ordenes.findForUpdate(12L)).thenReturn(Optional.of(orden));

        assertThatThrownBy(() -> servicio.registrarResultadoDetalle(12L, 71L, resultado()))
                .isInstanceOf(EntityNotFoundException.class);
        verify(ordenes, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = OrdenLaboratorio.EstadoOrden.class, names = {"ENTREGADA", "CANCELADA"})
    void impideReabrirUnaOrdenCerrada(OrdenLaboratorio.EstadoOrden estado) {
        var orden = OrdenLaboratorio.builder().id(12L).estado(estado).build();
        when(ordenes.findForUpdate(12L)).thenReturn(Optional.of(orden));

        servicio.cambiarEstadoOrden(12L, estado);
        assertThatThrownBy(() -> servicio.cambiarEstadoOrden(12L, OrdenLaboratorio.EstadoOrden.PENDIENTE))
                .isInstanceOf(IllegalStateException.class);
        assertThat(orden.getEstado()).isEqualTo(estado);
        verify(ordenes, never()).save(any());
    }

    private ResultadoLaboratorioDTO resultado() {
        var dto = new ResultadoLaboratorioDTO();
        dto.setResultado("Resultado de prueba");
        return dto;
    }
}
