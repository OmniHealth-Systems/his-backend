package com.clinic.consultas_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-citas", url = "${feign.client.config.ms-citas.url}")
public interface CitaClient {
    @GetMapping("/api/v1/citas/{id}")
    ReferenciaCita obtenerCita(@PathVariable("id") Long id);

    record ReferenciaCita(Long id, Long pacienteId, Long doctorId) {
    }
}
