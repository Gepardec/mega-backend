package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTask;

public interface CompleteMonthEndTaskUseCase {

    MonthEndTask execute(CompleteMonthEndTaskCommand command);
}
