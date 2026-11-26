package br.com.fullcycle.application.usecases;

import br.com.fullcycle.IntegrationTest;
import br.com.fullcycle.application.event.CancelEventUseCase;
import br.com.fullcycle.domain.customer.CustomerId;
import br.com.fullcycle.domain.event.Event;
import br.com.fullcycle.domain.event.EventRepository;
import br.com.fullcycle.domain.event.EventStatus;
import br.com.fullcycle.domain.event.ticket.Ticket;
import br.com.fullcycle.domain.event.ticket.TicketRepository;
import br.com.fullcycle.domain.event.ticket.TicketStatus;
import br.com.fullcycle.domain.partner.Partner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CancelEventUseCaseIT extends IntegrationTest {

    @Autowired private EventRepository events;
    @Autowired private TicketRepository tickets;
    @Autowired private CancelEventUseCase cancelEvent;

    @Test
    void persistsCancellationAndCascadesThroughTheOutboxAndQueue() {
        final var partner = Partner.newPartner("Cinema", "45.123.123/0001-12", "cinema@example.com");
        final var event = events.create(Event.newEvent("Cinema", "2026-12-01", 10, partner));
        final var otherEvent = events.create(Event.newEvent("Concerto", "2026-12-02", 10, partner));
        final var first = tickets.create(Ticket.newTicket(CustomerId.unique(), event.eventId()));
        final var second = tickets.create(Ticket.newTicket(CustomerId.unique(), event.eventId()));
        final var unrelated = tickets.create(Ticket.newTicket(CustomerId.unique(), otherEvent.eventId()));

        assertEquals(Set.of(first, second), Set.copyOf(tickets.ticketsByEventId(event.eventId())));

        cancelEvent.execute(new CancelEventUseCase.Input(event.eventId().value()));

        assertEquals(EventStatus.CANCELLED, events.eventOfId(event.eventId()).orElseThrow().status());
        assertTimeoutPreemptively(Duration.ofSeconds(12), () -> {
            while (tickets.ticketsByEventId(event.eventId()).stream()
                    .anyMatch(ticket -> ticket.status() != TicketStatus.CANCELLED)) {
                Thread.sleep(50);
            }
        });
        assertEquals(TicketStatus.CANCELLED, tickets.ticketOfId(first.ticketId()).orElseThrow().status());
        assertEquals(TicketStatus.CANCELLED, tickets.ticketOfId(second.ticketId()).orElseThrow().status());
        assertEquals(TicketStatus.PENDING, tickets.ticketOfId(unrelated.ticketId()).orElseThrow().status());
    }
}
