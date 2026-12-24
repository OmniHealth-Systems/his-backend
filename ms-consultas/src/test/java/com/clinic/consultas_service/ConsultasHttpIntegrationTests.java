package com.clinic.consultas_service;

import com.clinic.consultas_service.repository.ConsultaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL",
        matches = "^jdbc:mysql://127\\.0\\.0\\.1:[0-9]{1,5}/his_codex_consultas\\?.+$")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1",
        "eureka.client.enabled=false",
        "spring.kafka.bootstrap-servers=127.0.0.1:53320",
        "spring.jpa.open-in-view=false"
})
class ConsultasHttpIntegrationTests {
    private static final String CONSULTAS = "/api/v1/consultas";
    private static final HttpServer CITAS = iniciarCitas();

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private ConsultaRepository consultas;

    @DynamicPropertySource
    static void configurarCitas(DynamicPropertyRegistry registry) {
        registry.add("feign.client.config.ms-citas.url",
                () -> "http://127.0.0.1:" + CITAS.getAddress().getPort());
    }

    @AfterAll
    static void detenerCitas() {
        CITAS.stop(0);
    }

    @Test
    void registraLeeYListaLaConsultaConSuDiagnostico() {
        var respuesta = http.postForEntity(CONSULTAS, solicitud(71L, 12L), JsonNode.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(respuesta.getBody().path("citaId").asLong()).isEqualTo(71L);
        assertThat(respuesta.getBody().path("pacienteId").asLong()).isEqualTo(12L);
        var id = respuesta.getBody().path("id").asLong();

        var consulta = http.getForEntity(CONSULTAS + "/" + id, JsonNode.class);
        assertThat(consulta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(consulta.getBody().path("diagnosticos").size()).isEqualTo(1);

        var listado = http.getForEntity(CONSULTAS, JsonNode.class);
        assertThat(listado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listado.getBody()).anySatisfy(fila -> {
            assertThat(fila.path("id").asLong()).isEqualTo(id);
            assertThat(fila.path("doctorId").asLong()).isEqualTo(8L);
            assertThat(fila.has("pacienteNombre")).isFalse();
            assertThat(fila.has("doctorNombre")).isFalse();
        });
    }

    @Test
    void admiteRegistrarUnaConsultaSinCita() {
        var respuesta = http.postForEntity(CONSULTAS, solicitud(null, 12L), JsonNode.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(respuesta.getBody().path("citaId").isNull()).isTrue();
    }

    @Test
    void rechazaIdentificadoresQueNoCoincidenYSinPersistir() {
        verificarRechazo(71L, 13L, HttpStatus.CONFLICT);
    }

    @Test
    void rechazaUnaReferenciaDeCitaInvalidaYDevuelve404PorConsultaInexistente() {
        verificarRechazo(99L, 12L, HttpStatus.CONFLICT);
        var consulta = http.getForEntity(CONSULTAS + "/" + Long.MAX_VALUE, JsonNode.class);
        assertThat(consulta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void distingueUnFalloDeCitasDeUnaRespuestaIncompleta() {
        verificarRechazo(72L, 12L, HttpStatus.SERVICE_UNAVAILABLE);
        verificarRechazo(73L, 12L, HttpStatus.BAD_GATEWAY);
    }

    private void verificarRechazo(Long citaId, Long pacienteId, HttpStatus status) {
        var filas = consultas.count();
        var respuesta = http.postForEntity(CONSULTAS, solicitud(citaId, pacienteId), JsonNode.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(status);
        assertThat(consultas.count()).isEqualTo(filas);
    }

    private static Map<String, Object> solicitud(Long citaId, Long pacienteId) {
        var consulta = new LinkedHashMap<String, Object>();
        if (citaId != null) {
            consulta.put("citaId", citaId);
        }
        consulta.put("pacienteId", pacienteId);
        consulta.put("doctorId", 8L);
        consulta.put("diagnosticos", List.of(Map.of(
                "codigoCie10", "X00",
                "descripcion", "Registro sintético para pruebas",
                "tipo", "PRESUNTIVO")));
        return consulta;
    }

    private static HttpServer iniciarCitas() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/v1/citas/", request -> {
                switch (request.getRequestURI().getPath()) {
                    case "/api/v1/citas/71" ->
                            responder(request, 200, "{\"id\":71,\"pacienteId\":12,\"doctorId\":8,\"sedeId\":2}");
                    case "/api/v1/citas/72" -> responder(request, 503, "{}");
                    case "/api/v1/citas/73" -> responder(request, 200, "{\"id\":73}");
                    default -> responder(request, 404, "{}");
                }
            });
            server.start();
            return server;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static void responder(HttpExchange request, int status, String body) throws IOException {
        try (request) {
            var bytes = body.getBytes(StandardCharsets.UTF_8);
            request.getResponseHeaders().set("Content-Type", "application/json");
            request.sendResponseHeaders(status, bytes.length);
            request.getResponseBody().write(bytes);
        }
    }
}
