package com.clinic.Franquicia_service;

import com.clinic.Franquicia_service.repository.ClinicaRepository;
import com.clinic.Franquicia_service.repository.SedeRepository;
import com.clinic.Franquicia_service.service.ClinicaService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SedeDisponibilidadTest {
    private final SedeRepository sedes = mock(SedeRepository.class);
    private final ClinicaService clinicas = new ClinicaService(mock(ClinicaRepository.class), sedes);

    @Test
    void confirmaLaSedeActivaPorSuEstadoPersistido() {
        when(sedes.existsByIdAndEstado(2L, "ACTIVO")).thenReturn(true);
        assertThat(clinicas.isSedeDisponible(2L)).isTrue();
        verify(sedes).existsByIdAndEstado(2L, "ACTIVO");
    }

    @Test
    void rechazaUnaSedeQueNoTieneEstadoActivo() {
        assertThat(clinicas.isSedeDisponible(3L)).isFalse();
        verify(sedes).existsByIdAndEstado(3L, "ACTIVO");
    }
}
