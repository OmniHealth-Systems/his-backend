package com.clinic.Informe_service.client;

import com.clinic.Informe_service.DTO.PacienteDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// PacientesClient.java
@FeignClient(name = "pacientes-service", url = "${feign.client.config.ms-pacientes.url}")
public interface PacientesClient {

    @GetMapping("/api/v1/pacientes/{id}")
    PacienteDTO getPacienteById(@PathVariable Long id);
}