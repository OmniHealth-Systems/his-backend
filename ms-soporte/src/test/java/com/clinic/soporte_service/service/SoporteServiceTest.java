package com.clinic.soporte_service.service;

import com.clinic.soporte_service.domain.ComentarioTicket;
import com.clinic.soporte_service.domain.TicketSoporte;
import com.clinic.soporte_service.repository.ComentarioTicketRepository;
import com.clinic.soporte_service.repository.FAQRepository;
import com.clinic.soporte_service.repository.TicketSoporteRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SoporteServiceTest {
    private final TicketSoporteRepository tickets = mock(TicketSoporteRepository.class);
    private final ComentarioTicketRepository comentarios = mock(ComentarioTicketRepository.class);
    private final SoporteService servicio = new SoporteService(tickets, comentarios, mock(FAQRepository.class));

    @Test
    void guardaFechaCuandoSeResuelveElTicket() {
        var ticket = new TicketSoporte();
        when(tickets.findById("ticket-1")).thenReturn(Optional.of(ticket));
        servicio.cambiarEstado("ticket-1", TicketSoporte.EstadoTicket.RESUELTO);
        assertThat(ticket.getEstado()).isEqualTo(TicketSoporte.EstadoTicket.RESUELTO);
        assertThat(ticket.getFechaResolucion()).isNotNull();
        verify(tickets).save(ticket);
    }

    @Test
    void noPersisteComentariosDeTicketsInexistentes() {
        when(tickets.findById("sin-ticket")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.agregarComentario("sin-ticket", new ComentarioTicket()))
                .isInstanceOf(EntityNotFoundException.class);
        verifyNoInteractions(comentarios);
    }
}
