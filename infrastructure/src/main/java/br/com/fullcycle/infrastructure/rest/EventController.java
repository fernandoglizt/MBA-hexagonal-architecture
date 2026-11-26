package br.com.fullcycle.infrastructure.rest;

import br.com.fullcycle.application.event.CancelEventUseCase;
import br.com.fullcycle.application.event.CreateEventUseCase;
import br.com.fullcycle.application.event.GetEventByIdUseCase;
import br.com.fullcycle.application.event.SubscribeCustomerToEventUseCase;
import br.com.fullcycle.domain.exceptions.ValidationException;
import br.com.fullcycle.infrastructure.dtos.NewEventDTO;
import br.com.fullcycle.infrastructure.dtos.SubscribeDTO;
import br.com.fullcycle.infrastructure.rest.presenters.GetEventByIdResponseEntity;
import br.com.fullcycle.infrastructure.rest.presenters.PublicGetEventByIdResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Objects;

// Adapter
@RestController
@RequestMapping(value = "events")
public class EventController {

    private final CreateEventUseCase createEventUseCase;
    private final SubscribeCustomerToEventUseCase subscribeCustomerToEventUseCase;

    private final CancelEventUseCase cancelEventUseCase;
    private final GetEventByIdUseCase getEventByIdUseCase;
    private final GetEventByIdResponseEntity fullPresenter;
    private final PublicGetEventByIdResponseEntity publicPresenter;

    public EventController(
            final CreateEventUseCase createEventUseCase,
            final SubscribeCustomerToEventUseCase subscribeCustomerToEventUseCase,
            final CancelEventUseCase cancelEventUseCase,
            final GetEventByIdUseCase getEventByIdUseCase,
            final GetEventByIdResponseEntity fullPresenter,
            final PublicGetEventByIdResponseEntity publicPresenter
    ) {
        this.createEventUseCase = Objects.requireNonNull(createEventUseCase);
        this.subscribeCustomerToEventUseCase = Objects.requireNonNull(subscribeCustomerToEventUseCase);
        this.cancelEventUseCase = Objects.requireNonNull(cancelEventUseCase);
        this.getEventByIdUseCase = Objects.requireNonNull(getEventByIdUseCase);
        this.fullPresenter = Objects.requireNonNull(fullPresenter);
        this.publicPresenter = Objects.requireNonNull(publicPresenter);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<?> create(@RequestBody NewEventDTO dto) {
        try {
            final var output =
                    createEventUseCase.execute(new CreateEventUseCase.Input(dto.date(), dto.name(), dto.partnerId(), dto.totalSpots()));

            return ResponseEntity.created(URI.create("/events/" + output.id())).body(output);
        } catch (ValidationException ex) {
            return ResponseEntity.unprocessableEntity().body(ex.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(
            @PathVariable String id,
            @RequestHeader(name = "X-Public", defaultValue = "false") boolean publicView
    ) {
        final var input = new GetEventByIdUseCase.Input(id);
        return publicView ? getEventByIdUseCase.execute(input, publicPresenter)
                : getEventByIdUseCase.execute(input, fullPresenter);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(@PathVariable String id) {
        try {
            return ResponseEntity.ok(cancelEventUseCase.execute(new CancelEventUseCase.Input(id)));
        } catch (ValidationException ex) {
            return ResponseEntity.unprocessableEntity().body(ex.getMessage());
        }
    }

    @PostMapping(value = "/{id}/subscribe")
    public ResponseEntity<?> subscribe(@PathVariable String id, @RequestBody SubscribeDTO dto) {
        try {
            final var output =
                    subscribeCustomerToEventUseCase.execute(new SubscribeCustomerToEventUseCase.Input(dto.customerId(), id));

            return ResponseEntity.ok(output);
        } catch (ValidationException ex) {
            return ResponseEntity.unprocessableEntity().body(ex.getMessage());
        }
    }
}
