package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.domain.event.ClarificationCompletedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;

@ApplicationScoped
@Transactional
public class CompleteMonthEndClarificationService implements CompleteMonthEndClarificationUseCase {

    private final MonthEndClarificationRepository monthEndClarificationRepository;
    private final Clock clock;
    private final Event<ClarificationCompletedEvent> clarificationCompletedEvent;

    @Inject
    public CompleteMonthEndClarificationService(
            MonthEndClarificationRepository monthEndClarificationRepository,
            Clock clock,
            Event<ClarificationCompletedEvent> clarificationCompletedEvent
    ) {
        this.monthEndClarificationRepository = monthEndClarificationRepository;
        this.clock = clock;
        this.clarificationCompletedEvent = clarificationCompletedEvent;
    }

    @Override
    public MonthEndClarification execute(CompleteMonthEndClarificationCommand command) {
        MonthEndClarification clarification = monthEndClarificationRepository.findById(command.clarificationId())
                .orElseThrow(() -> new DomainException(
                        ErrorCode.CLARIFICATION_NOT_FOUND,
                        "month-end clarification not found: " + command.clarificationId().value()
                ));

        MonthEndClarification completedClarification = clarification.resolve(command.actorId(), command.resolutionNote(), clock.instant());
        if (!completedClarification.equals(clarification)) {
            monthEndClarificationRepository.save(completedClarification);
            clarificationCompletedEvent.fire(new ClarificationCompletedEvent(completedClarification));
            Log.infof("Completed month-end clarification %s by actor %s", command.clarificationId().value(), command.actorId().value());
        }

        return completedClarification;
    }
}
