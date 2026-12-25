package com.clinic.laboratorio_service.service;

import com.clinic.laboratorio_service.DTO.ResultadoLaboratorioDTO;
import com.clinic.laboratorio_service.domain.DetalleOrden;
import com.clinic.laboratorio_service.domain.ExamenCatalogo;
import com.clinic.laboratorio_service.domain.OrdenLaboratorio;
import com.clinic.laboratorio_service.repository.ExamenCatalogoRepository;
import com.clinic.laboratorio_service.repository.OrdenLaboratorioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL",
        matches = "^jdbc:mysql://127\\.0\\.0\\.1:[0-9]{1,5}/his_codex_laboratorio\\?.+$")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "eureka.client.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.kafka.bootstrap-servers=127.0.0.1:53320",
        "spring.jpa.open-in-view=false"
})
class LaboratorioMysqlTest {
    @Autowired private LaboratorioService servicio;
    @Autowired private OrdenLaboratorioRepository ordenes;
    @Autowired private ExamenCatalogoRepository examenes;
    @Autowired private TransactionTemplate transaction;

    @Test
    void procesaDosResultadosConcurrentesSinPerderElEstadoFinal() throws Exception {
        var examen = examenes.save(ExamenCatalogo.builder().codigo("QA-01").nombre("Examen sintético")
                .categoria("QA").precio(0d).build());
        var orden = ordenes.save(OrdenLaboratorio.builder().pacienteId(21L).fechaOrden(LocalDateTime.now())
                .detalles(new ArrayList<>(List.of(
                        DetalleOrden.builder().examen(examen).build(),
                        DetalleOrden.builder().examen(examen).build()))).build());
        var primerDetalle = orden.getDetalles().get(0).getId();
        var segundoDetalle = orden.getDetalles().get(1).getId();

        var primeroRegistrado = new CountDownLatch(1);
        var segundoIniciado = new CountDownLatch(1);
        var confirmarPrimero = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var primero = executor.submit(() -> transaction.executeWithoutResult(status -> {
                servicio.registrarResultadoDetalle(orden.getId(), primerDetalle, resultado("A"));
                primeroRegistrado.countDown();
                esperar(confirmarPrimero);
            }));
            try {
                esperar(primeroRegistrado);
                var segundo = executor.submit(() -> {
                    segundoIniciado.countDown();
                    return servicio.registrarResultadoDetalle(orden.getId(), segundoDetalle, resultado("B"));
                });
                esperar(segundoIniciado);
                assertThatThrownBy(() -> segundo.get(300, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                confirmarPrimero.countDown();
                primero.get(10, TimeUnit.SECONDS);
                assertThat(segundo.get(10, TimeUnit.SECONDS).getEstado())
                        .isEqualTo(OrdenLaboratorio.EstadoOrden.RESULTADOS_LISTOS);
            } finally {
                confirmarPrimero.countDown();
            }
        }

        transaction.executeWithoutResult(status -> {
            var persistida = ordenes.findById(orden.getId()).orElseThrow();
            assertThat(persistida.getEstado()).isEqualTo(OrdenLaboratorio.EstadoOrden.RESULTADOS_LISTOS);
            assertThat(persistida.getDetalles()).extracting(DetalleOrden::getResultado)
                    .containsExactlyInAnyOrder("A", "B");
        });
    }

    private static void esperar(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(error);
        }
    }

    private static ResultadoLaboratorioDTO resultado(String texto) {
        var resultado = new ResultadoLaboratorioDTO();
        resultado.setResultado(texto);
        return resultado;
    }
}
