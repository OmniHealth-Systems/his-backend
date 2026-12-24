package com.clinic.turnos_service.service;

import com.clinic.turnos_service.domain.Turno;
import com.clinic.turnos_service.repository.TurnoRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TurnoServiceTest {
    private final TurnoRepository turnos = mock(TurnoRepository.class);
    private final TurnoService servicio = new TurnoService(turnos);

    @Test
    void reservaElTurnoDisponibleConLaCitaSolicitada() {
        var turno = Turno.builder().estado(Turno.EstadoTurno.DISPONIBLE).build();
        when(turnos.buscarPorIdParaActualizar(10L)).thenReturn(Optional.of(turno));
        servicio.reservarTurno(10L, 71L);
        assertThat(turno.getEstado()).isEqualTo(Turno.EstadoTurno.RESERVADO);
        assertThat(turno.getCitaId()).isEqualTo(71L);
        verify(turnos).save(turno);
    }

    @Test
    void conservaLaReservaExistenteSiElTurnoYaEstaOcupado() {
        var turno = Turno.builder().estado(Turno.EstadoTurno.RESERVADO).citaId(71L).build();
        when(turnos.buscarPorIdParaActualizar(10L)).thenReturn(Optional.of(turno));
        assertThatThrownBy(() -> servicio.reservarTurno(10L, 72L)).isInstanceOf(IllegalStateException.class);
        assertThat(turno.getCitaId()).isEqualTo(71L);
        verify(turnos, never()).save(any());
    }
}
