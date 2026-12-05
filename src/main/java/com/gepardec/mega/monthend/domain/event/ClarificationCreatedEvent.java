package com.gepardec.mega.monthend.domain.event;

import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.shared.domain.model.UserId;

import java.util.Set;

public record ClarificationCreatedEvent(
        MonthEndClarificationId clarificationId,
        SourceSystem sourceSystem,
        UserId creator,
        UserId subjectEmployeeId,
        String text,
        Set<UserId> eligibleProjectLeadIds
) {
}
