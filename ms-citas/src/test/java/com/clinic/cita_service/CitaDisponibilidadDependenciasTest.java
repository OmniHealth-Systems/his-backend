package com.clinic.cita_service;

import com.clinic.cita_service.client.FranquiciasClient;
import com.clinic.cita_service.client.PacientesClient;
import com.clinic.cita_service.client.PersonalClient;
import com.clinic.cita_service.exception.ServiceUnavailableException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Answers.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

class CitaDisponibilidadDependenciasTest {

    @Test
    void pacientesNoConfirmaLaIdentidadAnteUnFallo() {
        var cliente = mock(PacientesClient.class, CALLS_REAL_METHODS);
        var fallo = new IllegalStateException("pacientes temporal fuera de servicio");
        assertThatThrownBy(() -> cliente.checkPacienteExisteFallback(12L, fallo))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasCause(fallo);
    }

    @Test
    void usuariosNoConfirmaLaDisponibilidadAnteUnFallo() {
        var cliente = mock(PersonalClient.class, CALLS_REAL_METHODS);
        var fallo = new IllegalStateException("usuarios temporal fuera de servicio");
        assertThatThrownBy(() -> cliente.checkDoctorDisponibleFallback(8L, fallo))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasCause(fallo);
    }

    @Test
    void sedesNoConfirmaLaDisponibilidadAnteUnFallo() {
        var cliente = mock(FranquiciasClient.class, CALLS_REAL_METHODS);
        var fallo = new IllegalStateException("sedes temporal fuera de servicio");
        assertThatThrownBy(() -> cliente.checkSedeDisponibleFallback(2L, fallo))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasCause(fallo);
    }
}
