package com.clinic.logistica_service.service;

import com.clinic.logistica_service.domain.InsumoHospitalario;
import com.clinic.logistica_service.domain.MovimientoStock;
import com.clinic.logistica_service.repository.InsumoRepository;
import com.clinic.logistica_service.repository.MovimientoStockRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL",
        matches = "^jdbc:mysql://127\\.0\\.0\\.1:[0-9]{1,5}/his_codex_fase_v_logistica\\?.+$")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "eureka.client.enabled=false",
        "spring.jpa.open-in-view=false"
})
class LogisticaMysqlTest {
    @Autowired private LogisticaService servicio;
    @Autowired private InsumoRepository insumos;
    @Autowired private MovimientoStockRepository movimientos;
    @Autowired private TransactionTemplate transaccion;

    @Test
    void dosEgresosConcurrentesNoConsumenLasMismasUnidades() throws Exception {
        long id = crearInsumo("QA-EGRESO", 4, 2).getId();
        var primeroEscribio = new CountDownLatch(1);
        var segundoComenzo = new CountDownLatch(1);
        var confirmar = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var primero = executor.submit(() -> transaccion.executeWithoutResult(status -> {
                servicio.registrarMovimiento(id, 3, MovimientoStock.TipoMovimiento.EGRESO, "QA", 2L, null);
                primeroEscribio.countDown();
                esperar(confirmar);
            }));
            try {
                esperar(primeroEscribio);
                var segundo = executor.submit(() -> {
                    segundoComenzo.countDown();
                    return servicio.registrarMovimiento(id, 3, MovimientoStock.TipoMovimiento.EGRESO, "QA", 2L, null);
                });
                esperar(segundoComenzo);
                assertThatThrownBy(() -> segundo.get(300, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                confirmar.countDown();
                primero.get(10, TimeUnit.SECONDS);
                assertThatThrownBy(() -> segundo.get(10, TimeUnit.SECONDS))
                        .isInstanceOf(ExecutionException.class)
                        .hasCauseInstanceOf(IllegalStateException.class);
            } finally {
                confirmar.countDown();
            }
        }

        assertThat(insumos.findById(id).orElseThrow().getStockActual()).isEqualTo(1);
        assertThat(movimientos.findByInsumoId(id))
                .singleElement().satisfies(mov -> {
                    assertThat(mov.getCantidad()).isEqualTo(3);
                    assertThat(mov.getStockAnterior()).isEqualTo(4);
                    assertThat(mov.getStockPosterior()).isEqualTo(1);
                });
    }

    @Test
    void rollbackConservaSaldoYNoRegistraMovimiento() {
        long id = crearInsumo("QA-ROLLBACK", 4, 2).getId();
        transaccion.executeWithoutResult(status -> {
            servicio.registrarMovimiento(id, 3, MovimientoStock.TipoMovimiento.INGRESO, "QA", 2L, null);
            status.setRollbackOnly();
        });
        assertThat(insumos.findById(id).orElseThrow().getStockActual()).isEqualTo(4);
        assertThat(movimientos.findByInsumoId(id)).isEmpty();
    }

    @Test
    void alertaComparaConElMinimoDeCadaInsumo() {
        long conAlerta = crearInsumo("QA-MINIMO-ALTO", 15, 15).getId();
        long sinAlerta = crearInsumo("QA-MINIMO-BAJO", 8, 4).getId();

        assertThat(servicio.listarAlertasStockMinimo()).extracting(InsumoHospitalario::getId)
                .contains(conAlerta).doesNotContain(sinAlerta);
    }

    private InsumoHospitalario crearInsumo(String codigo, int stock, int minimo) {
        return insumos.save(InsumoHospitalario.builder()
                .nombre("Insumo sintético").codigoBarras(codigo)
                .categoria(InsumoHospitalario.CategoriaInsumo.OTRO)
                .unidadMedida("UNIDAD").sedeId(2L)
                .estado(InsumoHospitalario.EstadoInsumo.ACTIVO)
                .stockActual(stock).stockMinimo(minimo).build());
    }

    private static void esperar(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(error);
        }
    }
}
