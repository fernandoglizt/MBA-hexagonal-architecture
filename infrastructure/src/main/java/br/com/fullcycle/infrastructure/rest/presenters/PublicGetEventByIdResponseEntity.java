package br.com.fullcycle.infrastructure.rest.presenters;

import br.com.fullcycle.application.Presenter;
import br.com.fullcycle.application.event.GetEventByIdUseCase;
import br.com.fullcycle.domain.exceptions.ValidationException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class PublicGetEventByIdResponseEntity
        implements Presenter<Optional<GetEventByIdUseCase.Output>, ResponseEntity<?>> {

    @Override
    public ResponseEntity<?> present(final Optional<GetEventByIdUseCase.Output> output) {
        return output.map(event -> ResponseEntity.ok(new PublicEvent(event.id(), event.status())))
                .orElseGet(ResponseEntity.notFound()::build);
    }

    @Override
    public ResponseEntity<?> present(final Throwable error) {
        if (error instanceof ValidationException) {
            return ResponseEntity.notFound().build();
        }
        throw new IllegalStateException("Could not load event", error);
    }

    public record PublicEvent(String id, String status) {
    }
}
