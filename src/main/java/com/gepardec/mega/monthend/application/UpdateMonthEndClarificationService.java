package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.UserId;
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
    public MonthEndClarification execute(MonthEndClarificationId clarificationId, UserId actorId, String text) {
        MonthEndClarification clarification = monthEndClarificationRepository.findById(clarificationId)
                .orElseThrow(() -> new DomainException(
                        ErrorCode.CLARIFICATION_NOT_FOUND,
                        "month-end clarification not found: " + clarificationId.value()
                ));

        MonthEndClarification updatedClarification = clarification.editText(actorId, text, clock.instant());
        monthEndClarificationRepository.save(updatedClarification);
        Log.infof("Updated month-end clarification %s", clarificationId.value());
        return updatedClarification;
    }
}
