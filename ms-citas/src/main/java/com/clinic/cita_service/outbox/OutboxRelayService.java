package com.clinic.cita_service.outbox;

import com.clinic.cita_service.domain.OutboxEvent;
import com.clinic.cita_service.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxRelayService {

    public static final int DEFAULT_MAX_ATTEMPTS = 5;

    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public OutboxEvent enqueue(String aggregateType, String aggregateId, String topic, String payload) {
        OutboxEvent event = new OutboxEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setTopic(topic);
        event.setPayload(payload);
        event.setStatus(OutboxEvent.Status.PENDING);
        event.setAttempts(0);
        event.setCreatedAt(LocalDateTime.now());
        return outboxEventRepository.save(event);
    }

    @Transactional
    public int dispatchDue(EventPublisher publisher, LocalDateTime now, int maxAttempts) {
        List<OutboxEvent> due = outboxEventRepository.findDueEvents(now);
        int sentCount = 0;

        for (OutboxEvent event : due) {
            try {
                publisher.publish(event.getTopic(), event.getEventId(), event.getPayload());
                event.setStatus(OutboxEvent.Status.SENT);
                event.setSentAt(now);
                event.setLastError(null);
                sentCount++;
            } catch (Exception ex) {
                int attempts = event.getAttempts() + 1;
                event.setAttempts(attempts);
                String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                event.setLastError(msg.length() > 500 ? msg.substring(0, 500) : msg);
                if (attempts >= maxAttempts) {
                    event.setStatus(OutboxEvent.Status.DEAD_LETTER);
                    event.setNextRetryAt(null);
                    log.error("Outbox event {} moved to DEAD_LETTER after {} attempts", event.getEventId(), attempts);
                } else {
                    long backoffSeconds = Math.min(300L, (long) Math.pow(2, attempts));
                    event.setStatus(OutboxEvent.Status.RETRY);
                    event.setNextRetryAt(now.plusSeconds(backoffSeconds));
                }
            }
            outboxEventRepository.save(event);
        }
        return sentCount;
    }
}
