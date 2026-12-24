package com.clinic.auditoria_service.kafka;

import com.clinic.auditoria_service.domain.RegistroAuditoria;
import com.clinic.auditoria_service.repository.RegistroAuditoriaRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditoriaKafkaConsumerTest {
    private final RegistroAuditoriaRepository auditoria = mock(RegistroAuditoriaRepository.class);
    private final AuditoriaKafkaConsumer consumidor = new AuditoriaKafkaConsumer(auditoria);

    @Test
    void conservaTopicoEntidadYPayloadDelEvento() {
        consumidor.auditarEvento(evento());
        var captor = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(auditoria).save(captor.capture());
        assertThat(captor.getValue().getTopicoKafka()).isEqualTo("citas-eventos");
        assertThat(captor.getValue().getEntidadId()).isEqualTo("cita-12");
        assertThat(captor.getValue().getPayloadJson()).isEqualTo("{\"tipo\":\"sintetico\"}");
    }

    @Test
    void propagaElFalloDelAlmacenamientoParaElReintento() {
        var fallo = new IllegalStateException("Bodega de prueba pendiente");
        when(auditoria.save(any(RegistroAuditoria.class))).thenThrow(fallo);
        assertThatThrownBy(() -> consumidor.auditarEvento(evento())).hasCause(fallo);
    }

    private ConsumerRecord<String, String> evento() {
        return new ConsumerRecord<>("citas-eventos", 1, 3, "cita-12", "{\"tipo\":\"sintetico\"}");
    }
}
