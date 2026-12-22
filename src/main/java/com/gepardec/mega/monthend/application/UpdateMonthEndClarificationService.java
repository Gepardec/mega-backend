package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;

@ApplicationScoped
@Transactional
public class UpdateMonthEndClarificationService implements UpdateMonthEndClarificationUseCase {

    private final MonthEndClarificationRepository monthEndClarificationRepository;
    private final Clock clock;

    @Inject
    public UpdateMonthEndClarificationService(
            MonthEndClarificationRepository monthEndClarificationRepository,
            Clock clock
    ) {
        this.monthEndClarificationRepository = monthEndClarificationRepository;
        this.clock = clock;
    }

    @Override
    public MonthEndClarification execute(UpdateMonthEndClarificationCommand command) {
        MonthEndClarification clarification = monthEndClarificationRepository.findById(command.clarificationId())
                .orElseThrow(() -> new DomainException(
                        ErrorCode.CLARIFICATION_NOT_FOUND,
                        "month-end clarification not found: " + command.clarificationId().value()
                ));

        MonthEndClarification updatedClarification = clarification.editText(command.actorId(), command.text(), clock.instant());
        monthEndClarificationRepository.save(updatedClarification);
        Log.infof("Updated month-end clarification %s", command.clarificationId().value());
        return updatedClarification;
    }
}
