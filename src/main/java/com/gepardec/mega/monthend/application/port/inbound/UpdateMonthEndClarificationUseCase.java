package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndClarification;

public interface UpdateMonthEndClarificationUseCase {

    MonthEndClarification execute(UpdateMonthEndClarificationCommand command);
}
