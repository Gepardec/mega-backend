package com.gepardec.mega.monthend.domain.event;

import com.gepardec.mega.monthend.domain.model.MonthEndClarification;

public record ClarificationCompletedEvent(MonthEndClarification clarification) {
}
