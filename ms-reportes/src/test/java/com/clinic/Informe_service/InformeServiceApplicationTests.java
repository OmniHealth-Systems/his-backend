package com.clinic.Informe_service;

import com.clinic.Informe_service.client.CitasClient;
import com.clinic.Informe_service.client.PacientesClient;
import com.clinic.Informe_service.client.PersonalClient;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class InformeServiceApplicationTests {
    private static final HttpServer SERVICIOS = iniciarServicios();

    @Autowired
    private CitasClient citas;

    @Autowired
    private PacientesClient pacientes;

    @Autowired
    private PersonalClient doctores;

    @DynamicPropertySource
    static void urls(DynamicPropertyRegistry registry) {
        var origin = "http://127.0.0.1:" + SERVICIOS.getAddress().getPort();
        registry.add("feign.client.config.ms-citas.url", () -> origin);
        registry.add("feign.client.config.ms-pacientes.url", () -> origin);
        registry.add("feign.client.config.ms-usuarios.url", () -> origin);
    }

    @AfterAll
    static void cerrarServicios() {
        SERVICIOS.stop(0);
    }

    @Test
    void usaRutasPublicadasYAdaptaLosDtosDeOrigen() {
        var cita = citas.getCitaById(71L);
        assertThat(cita.getIdCita()).isEqualTo(71L);
        assertThat(cita.getIdPaciente()).isEqualTo(12L);
        assertThat(cita.getIdDoctor()).isEqualTo(8L);
        assertThat(cita.getFechaHora()).isEqualTo(LocalDateTime.of(2026, 1, 15, 9, 30));

        var paciente = pacientes.getPacienteById(12L);
        assertThat(paciente.getIdPaciente()).isEqualTo(12L);
        assertThat(paciente.getNombreCompleto()).isEqualTo("Paciente Sintético");

        var doctor = doctores.getDoctorById(8L);
        assertThat(doctor.getIdDoctor()).isEqualTo(8L);
        assertThat(doctor.getNombreCompleto()).isEqualTo("Profesional Sintético");
        assertThat(doctor.getEspecialidad()).isEqualTo("Especialidad de prueba");
    }

    private static HttpServer iniciarServicios() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/v1/citas/71", request -> json(request, """
                    {"id":71,"pacienteId":12,"doctorId":8,"fechaCita":"2026-01-15","horaCita":"09:30"}
                    """));
            server.createContext("/api/v1/pacientes/12", request -> json(request, """
                    {"id":12,"nombre":"Paciente","apellidos":"Sintético"}
                    """));
            server.createContext("/api/v1/doctores/8", request -> json(request, """
                    {"id":8,"nombreCompleto":"Profesional Sintético",
                     "especialidad":{"id":3,"nombre":"Especialidad de prueba"}}
                    """));
            server.start();
            return server;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static void json(HttpExchange request, String body) throws IOException {
        try (request) {
            var bytes = body.getBytes(StandardCharsets.UTF_8);
            request.getResponseHeaders().set("Content-Type", "application/json");
            request.sendResponseHeaders(200, bytes.length);
            request.getResponseBody().write(bytes);
        }
    }
}
