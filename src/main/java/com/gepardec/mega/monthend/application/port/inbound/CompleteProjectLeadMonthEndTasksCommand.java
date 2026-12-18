package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;

public record CompleteProjectLeadMonthEndTasksCommand(YearMonth month, ProjectId projectId, MonthEndTaskType type,
                                                      UserId actorId) {

    public CompleteProjectLeadMonthEndTasksCommand {
        Objects.requireNonNull(month, "month must not be null");
        Objects.requireNonNull(projectId, "projectId must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
    }
}
