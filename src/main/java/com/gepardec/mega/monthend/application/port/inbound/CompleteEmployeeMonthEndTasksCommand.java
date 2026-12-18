package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;

public record CompleteEmployeeMonthEndTasksCommand(YearMonth month, UserId actorId) {

    public CompleteEmployeeMonthEndTasksCommand {
        Objects.requireNonNull(month, "month must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
    }
}
