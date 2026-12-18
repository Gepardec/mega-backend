package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;

public record PrematureMonthEndPreparationCommand(YearMonth month, UserId actorId, String clarificationText) {

    public PrematureMonthEndPreparationCommand {
        Objects.requireNonNull(month, "month must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
    }
}
