package br.com.fullcycle.application.event;

import br.com.fullcycle.application.repository.InMemoryCustomerRepository;
import br.com.fullcycle.application.repository.InMemoryEventRepository;
import br.com.fullcycle.application.repository.InMemoryTicketRepository;
import br.com.fullcycle.application.ticket.CancelEventTicketsUseCase;
import br.com.fullcycle.domain.customer.Customer;
import br.com.fullcycle.domain.customer.CustomerId;
import br.com.fullcycle.domain.event.Event;
import br.com.fullcycle.domain.event.EventCancelled;
import br.com.fullcycle.domain.event.EventId;
import br.com.fullcycle.domain.event.ticket.Ticket;
import br.com.fullcycle.domain.event.ticket.TicketStatus;
import br.com.fullcycle.domain.exceptions.ValidationException;
import br.com.fullcycle.domain.partner.Partner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventCancellationUseCasesTest {

    private final InMemoryEventRepository events = new InMemoryEventRepository();
    private final InMemoryTicketRepository tickets = new InMemoryTicketRepository();
    private final InMemoryCustomerRepository customers = new InMemoryCustomerRepository();
    private final CancelEventUseCase cancelEvent = new CancelEventUseCase(events);
    private final GetEventByIdUseCase getEvent = new GetEventByIdUseCase(events);
    private final CancelEventTicketsUseCase cancelTickets = new CancelEventTicketsUseCase(tickets);

    @Test
    void cancelsAnEventWithoutTouchingTicketsUntilTheDomainEventIsHandled() {
        final var event = events.create(Event.newEvent("Cinema", "2026-12-01", 10,
                Partner.newPartner("Cinema", "45.123.123/0001-12", "cinema@example.com")));
        final var id = event.eventId().value();
        final var first = tickets.create(Ticket.newTicket(CustomerId.unique(), event.eventId()));
        final var second = tickets.create(Ticket.newTicket(CustomerId.unique(), event.eventId()));
        final var other = tickets.create(Ticket.newTicket(CustomerId.unique(), EventId.unique()));

        assertEquals("ACTIVE", getEvent.execute(new GetEventByIdUseCase.Input(id)).orElseThrow().status());
        assertEquals(new CancelEventUseCase.Output(id, "CANCELLED"), cancelEvent.execute(new CancelEventUseCase.Input(id)));
        assertEquals(new GetEventByIdUseCase.Output(id, "Cinema", "2026-12-01", 10, "CANCELLED"),
                getEvent.execute(new GetEventByIdUseCase.Input(id)).orElseThrow());
        assertEquals(TicketStatus.PENDING, first.status());
        assertEquals(TicketStatus.PENDING, second.status());
        assertTrue(event.allDomainEvents().stream().anyMatch(EventCancelled.class::isInstance));
        assertEquals("Event already cancelled", assertThrows(ValidationException.class,
                () -> cancelEvent.execute(new CancelEventUseCase.Input(id))).getMessage());

        final var customer = customers.create(Customer.newCustomer("John Doe", "123.456.789-00", "john@example.com"));
        final var subscribe = new SubscribeCustomerToEventUseCase(customers, events);
        assertEquals("Event is cancelled", assertThrows(ValidationException.class,
                () -> subscribe.execute(new SubscribeCustomerToEventUseCase.Input(customer.customerId().value(), id))).getMessage());

        final var message = new CancelEventTicketsUseCase.Input(id);
        assertEquals(2, cancelTickets.execute(message).cancelledTickets());
        assertEquals(TicketStatus.CANCELLED, first.status());
        assertEquals(TicketStatus.CANCELLED, second.status());
        assertEquals(TicketStatus.PENDING, other.status());
        assertEquals(0, cancelTickets.execute(message).cancelledTickets());
    }

    @Test
    void handlesAnUnknownEvent() {
        final var id = EventId.unique().value();

        assertTrue(getEvent.execute(new GetEventByIdUseCase.Input(id)).isEmpty());
        assertEquals("Event not found", assertThrows(ValidationException.class,
                () -> cancelEvent.execute(new CancelEventUseCase.Input(id))).getMessage());
        assertEquals(0, cancelTickets.execute(new CancelEventTicketsUseCase.Input(id)).cancelledTickets());
    }
}
