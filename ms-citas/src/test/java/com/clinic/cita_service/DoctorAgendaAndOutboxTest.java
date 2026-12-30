package com.clinic.cita_service;

import com.clinic.cita_service.domain.DoctorAgendaState;
import com.clinic.cita_service.domain.OutboxEvent;
import com.clinic.cita_service.exception.CitaConflictException;
import com.clinic.cita_service.outbox.EventPublisher;
import com.clinic.cita_service.outbox.OutboxRelayService;
import com.clinic.cita_service.repository.CitaRepository;
import com.clinic.cita_service.repository.DoctorAgendaStateRepository;
import com.clinic.cita_service.repository.OutboxEventRepository;
import com.clinic.cita_service.service.DoctorAgendaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorAgendaAndOutboxTest {

    @Mock
    private DoctorAgendaStateRepository agendaRepository;
    @Mock
    private CitaRepository citaRepository;
    @Mock
    private OutboxEventRepository outboxEventRepository;

    @InjectMocks
    private DoctorAgendaService doctorAgendaService;
    @InjectMocks
    private OutboxRelayService outboxRelayService;

    @Test
    void closeAgendaRejectsWhenActiveFutureAppointmentsExist() {
        DoctorAgendaState open = new DoctorAgendaState(7L, DoctorAgendaState.Status.OPEN);
        when(agendaRepository.findByDoctorIdForUpdate(7L)).thenReturn(Optional.of(open));
        when(citaRepository.countActiveFutureByDoctorId(eq(7L), any(LocalDate.class))).thenReturn(2L);

        CitaConflictException ex = assertThrows(CitaConflictException.class,
                () -> doctorAgendaService.closeAgenda(7L));
        assertTrue(ex.getMessage().contains("DOCTOR_HAS_ACTIVE_FUTURE_APPOINTMENTS"));
        assertEquals(DoctorAgendaState.Status.OPEN, open.getStatus());
        verify(agendaRepository, never()).save(any());
    }

    @Test
    void closeAgendaSucceedsAndIsIdempotentWhenNoActiveFutureAppointments() {
        DoctorAgendaState open = new DoctorAgendaState(8L, DoctorAgendaState.Status.OPEN);
        when(agendaRepository.findByDoctorIdForUpdate(8L)).thenReturn(Optional.of(open));
        when(citaRepository.countActiveFutureByDoctorId(eq(8L), any(LocalDate.class))).thenReturn(0L);
        when(agendaRepository.save(any(DoctorAgendaState.class))).thenAnswer(inv -> inv.getArgument(0));

        DoctorAgendaState closed = doctorAgendaService.closeAgenda(8L);
        assertEquals(DoctorAgendaState.Status.CLOSED, closed.getStatus());
        assertEquals(1L, closed.getVersion());

        // Repeat call is idempotent
        DoctorAgendaState closedAgain = doctorAgendaService.closeAgenda(8L);
        assertEquals(DoctorAgendaState.Status.CLOSED, closedAgain.getStatus());
        assertEquals(1L, closedAgain.getVersion());
    }

    @Test
    void lockAndEnsureOpenRejectsClosedAgenda() {
        DoctorAgendaState closed = new DoctorAgendaState(9L, DoctorAgendaState.Status.CLOSED);
        when(agendaRepository.findByDoctorIdForUpdate(9L)).thenReturn(Optional.of(closed));

        CitaConflictException ex = assertThrows(CitaConflictException.class,
                () -> doctorAgendaService.lockAndEnsureOpen(9L));
        assertTrue(ex.getMessage().contains("DOCTOR_INACTIVE"));
    }

    @Test
    void outboxTransitionsToSentOnPublishAck() {
        OutboxEvent evt = new OutboxEvent();
        evt.setEventId("evt-1");
        evt.setTopic("his.citas.created");
        evt.setPayload("{}");
        evt.setStatus(OutboxEvent.Status.PENDING);

        LocalDateTime now = LocalDateTime.now();
        when(outboxEventRepository.findDueEvents(now)).thenReturn(List.of(evt));
        EventPublisher publisher = (topic, id, payload) -> {};

        int sent = outboxRelayService.dispatchDue(publisher, now, 3);
        assertEquals(1, sent);
        assertEquals(OutboxEvent.Status.SENT, evt.getStatus());
        assertNotNull(evt.getSentAt());
    }

    @Test
    void outboxRetriesThenMovesToDeadLetterAfterMaxAttempts() {
        OutboxEvent evt = new OutboxEvent();
        evt.setEventId("evt-2");
        evt.setTopic("his.citas.created");
        evt.setPayload("{}");
        evt.setStatus(OutboxEvent.Status.PENDING);
        evt.setAttempts(0);

        LocalDateTime now = LocalDateTime.now();
        when(outboxEventRepository.findDueEvents(now)).thenReturn(List.of(evt));
        EventPublisher failing = (topic, id, payload) -> { throw new RuntimeException("Broker down"); };

        assertEquals(0, outboxRelayService.dispatchDue(failing, now, 2));
        assertEquals(OutboxEvent.Status.RETRY, evt.getStatus());
        assertEquals(1, evt.getAttempts());
        assertNotNull(evt.getNextRetryAt());

        assertEquals(0, outboxRelayService.dispatchDue(failing, now, 2));
        assertEquals(OutboxEvent.Status.DEAD_LETTER, evt.getStatus());
        assertEquals(2, evt.getAttempts());
        assertNull(evt.getNextRetryAt());
    }
}
