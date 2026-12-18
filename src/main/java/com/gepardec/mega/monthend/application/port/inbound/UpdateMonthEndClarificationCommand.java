package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.shared.domain.model.UserId;

import java.util.Objects;

public record UpdateMonthEndClarificationCommand(MonthEndClarificationId clarificationId, UserId actorId, String text) {

    public UpdateMonthEndClarificationCommand {
        Objects.requireNonNull(clarificationId, "clarificationId must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
    }
}
