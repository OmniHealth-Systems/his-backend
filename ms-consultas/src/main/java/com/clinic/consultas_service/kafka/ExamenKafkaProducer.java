package com.clinic.consultas_service.kafka;

import com.clinic.consultas_service.event.ExamenSolicitadoEvent;
import com.clinic.consultas_service.event.RecetaEmitidaEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamenKafkaProducer {

    public static final String TOPIC_EXAMENES_SOLICITADOS = "examenes-solicitados";
    public static final String TOPIC_RECETAS_EMITIDAS = "recetas-emitidas";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @TransactionalEventListener
    public void emitirExamenSolicitado(ExamenSolicitadoEvent event) {
        publicar(TOPIC_EXAMENES_SOLICITADOS, event.getConsultaId(), event);
    }

    @TransactionalEventListener
    public void emitirRecetaEmitida(RecetaEmitidaEvent event) {
        publicar(TOPIC_RECETAS_EMITIDAS, event.getConsultaId(), event);
    }

    private void publicar(String topic, Long consultaId, Object event) {
        try {
            kafkaTemplate.send(topic, String.valueOf(consultaId), event).whenComplete((resultado, error) -> {
                if (error != null) {
                    registrarFallo(topic, consultaId, error);
                }
            });
        } catch (RuntimeException error) {
            registrarFallo(topic, consultaId, error);
        }
    }

    private void registrarFallo(String topic, Long consultaId, Throwable error) {
        log.error("Kafka no confirmó el evento clínico. topic={}, consultaId={}, tipoError={}",
                topic, consultaId, error.getClass().getSimpleName());
    }
}
