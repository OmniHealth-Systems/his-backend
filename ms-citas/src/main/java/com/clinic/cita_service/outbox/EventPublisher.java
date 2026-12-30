package com.clinic.cita_service.outbox;

/**
 * Broker-agnostic publisher contract for HIS-03 Transactional Outbox.
 * Allows plugging in Kafka, Redpanda, RabbitMQ, or HTTP relay later
 * without changing domain services.
 */
public interface EventPublisher {
    void publish(String topic, String eventId, String payload) throws Exception;
}
