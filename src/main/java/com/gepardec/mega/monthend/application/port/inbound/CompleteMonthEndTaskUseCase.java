package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.shared.domain.model.UserId;

public interface CompleteMonthEndTaskUseCase {

    MonthEndTask execute(MonthEndTaskId taskId, UserId actorId);
}
