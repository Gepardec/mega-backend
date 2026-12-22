package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndClarification;

public interface CompleteMonthEndClarificationUseCase {

    MonthEndClarification execute(CompleteMonthEndClarificationCommand command);
}
