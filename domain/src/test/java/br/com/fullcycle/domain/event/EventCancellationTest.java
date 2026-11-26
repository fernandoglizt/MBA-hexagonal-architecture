package br.com.fullcycle.domain.event;

import br.com.fullcycle.domain.customer.CustomerId;
import br.com.fullcycle.domain.event.ticket.Ticket;
import br.com.fullcycle.domain.event.ticket.TicketStatus;
import br.com.fullcycle.domain.exceptions.ValidationException;
import br.com.fullcycle.domain.partner.Partner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventCancellationTest {

    @Test
    void cancelsAnActiveEventAndRecordsExactlyOneDomainEvent() {
        final var event = Event.newEvent("Cinema", "2026-12-01", 10,
                Partner.newPartner("Cinema", "45.123.123/0001-12", "cinema@example.com"));

        assertEquals(EventStatus.ACTIVE, event.status());
        event.cancel();

        assertEquals(EventStatus.CANCELLED, event.status());
        assertEquals(1, event.allDomainEvents().size());
        final var change = assertInstanceOf(EventCancelled.class, event.allDomainEvents().iterator().next());
        assertEquals("event.cancelled", change.type());
        assertEquals(event.eventId().value(), change.eventId());
        assertEquals("Event already cancelled", assertThrows(ValidationException.class, event::cancel).getMessage());
        assertEquals("Event is cancelled", assertThrows(ValidationException.class,
                () -> event.reserveTicket(CustomerId.unique())).getMessage());
        assertEquals(1, event.allDomainEvents().size());
        assertTrue(event.allTickets().isEmpty());
    }

    @Test
    void ticketCancellationCanBeRepeated() {
        final var ticket = Ticket.newTicket(CustomerId.unique(), EventId.unique());

        ticket.cancel();
        ticket.cancel();

        assertEquals(TicketStatus.CANCELLED, ticket.status());
    }
}
