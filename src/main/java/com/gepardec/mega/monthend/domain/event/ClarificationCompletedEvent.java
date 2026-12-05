package com.gepardec.mega.monthend.domain.event;

import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.shared.domain.model.UserId;

public record ClarificationCompletedEvent(
        MonthEndClarificationId clarificationId,
        UserId creator,
        UserId subjectEmployeeId,
        String text,
        UserId resolver
) {
}
