package com.clinic.consultas_service.kafka;

import com.clinic.consultas_service.event.ExamenSolicitadoEvent;
import com.clinic.consultas_service.event.RecetaEmitidaEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class ExamenKafkaProducerTest {
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
    private final ExamenKafkaProducer productor = new ExamenKafkaProducer(kafka);

    @Test
    void registraUnFalloTardioSinRegistrarElContenidoClinico(CapturedOutput salida) {
        var evento = RecetaEmitidaEvent.builder().consultaId(71L).build();
        var confirmacion = new CompletableFuture<SendResult<String, Object>>();
        when(kafka.send("recetas-emitidas", "71", evento)).thenReturn(confirmacion);

        productor.emitirRecetaEmitida(evento);
        assertThat(salida.getAll()).doesNotContain("Kafka no confirmó");
        confirmacion.completeExceptionally(new IllegalStateException("Contenido clínico sintético"));

        assertThat(salida.getAll()).contains("topic=recetas-emitidas", "consultaId=71", "IllegalStateException")
                .doesNotContain("Contenido clínico sintético");
    }

    @Test
    void conservaLaIdentidadDelEventoAnteUnFalloSincrono(CapturedOutput salida) {
        var evento = ExamenSolicitadoEvent.builder().consultaId(72L).build();
        when(kafka.send("examenes-solicitados", "72", evento))
                .thenThrow(new IllegalArgumentException("Contenido clínico sintético"));

        productor.emitirExamenSolicitado(evento);

        assertThat(salida.getAll()).contains("topic=examenes-solicitados", "consultaId=72", "IllegalArgumentException")
                .doesNotContain("Contenido clínico sintético");
    }
}
