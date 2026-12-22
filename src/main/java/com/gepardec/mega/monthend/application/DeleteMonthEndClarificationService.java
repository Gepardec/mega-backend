package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.DeleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.DeleteMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.domain.event.ClarificationDeletedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
@Transactional
public class DeleteMonthEndClarificationService implements DeleteMonthEndClarificationUseCase {

    private final MonthEndClarificationRepository monthEndClarificationRepository;
    private final Event<ClarificationDeletedEvent> clarificationDeletedEvent;

    @Inject
    public DeleteMonthEndClarificationService(
            MonthEndClarificationRepository monthEndClarificationRepository,
            Event<ClarificationDeletedEvent> clarificationDeletedEvent
    ) {
        this.monthEndClarificationRepository = monthEndClarificationRepository;
        this.clarificationDeletedEvent = clarificationDeletedEvent;
    }

    @Override
    public void execute(DeleteMonthEndClarificationCommand command) {
        MonthEndClarification clarification = monthEndClarificationRepository.findById(command.clarificationId())
                .orElseThrow(() -> new DomainException(
                        ErrorCode.CLARIFICATION_NOT_FOUND,
                        "month-end clarification not found: " + command.clarificationId().value()
                ));

        clarification.requireDeletableBy(command.actorId());

        monthEndClarificationRepository.delete(command.clarificationId());
        clarificationDeletedEvent.fire(new ClarificationDeletedEvent(clarification));
        Log.infof("Deleted month-end clarification %s by actor %s", command.clarificationId().value(), command.actorId().value());
    }
}
