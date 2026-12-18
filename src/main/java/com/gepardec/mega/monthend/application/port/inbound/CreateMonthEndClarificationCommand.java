package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;

public record CreateMonthEndClarificationCommand(YearMonth month, ProjectId projectId, UserId subjectEmployeeId,
                                                 UserId actorId, String text, MonthEndClarificationKind kind) {

    public CreateMonthEndClarificationCommand {
        Objects.requireNonNull(month, "month must not be null");
        Objects.requireNonNull(projectId, "projectId must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
    }
}
