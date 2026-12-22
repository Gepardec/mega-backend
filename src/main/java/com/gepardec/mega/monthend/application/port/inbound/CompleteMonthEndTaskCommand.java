package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.shared.domain.model.UserId;

import java.util.Objects;

public record CompleteMonthEndTaskCommand(MonthEndTaskId taskId, UserId actorId) {

    public CompleteMonthEndTaskCommand {
        Objects.requireNonNull(taskId, "taskId must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
    }
}
