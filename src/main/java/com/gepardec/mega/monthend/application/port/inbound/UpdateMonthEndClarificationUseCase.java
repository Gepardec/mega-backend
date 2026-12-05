package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.shared.domain.model.UserId;

public interface UpdateMonthEndClarificationUseCase {

    MonthEndClarification execute(MonthEndClarificationId clarificationId, UserId actorId, String text);
}
