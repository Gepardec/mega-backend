package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndClarification;

public interface CreateMonthEndClarificationUseCase {

    MonthEndClarification execute(CreateMonthEndClarificationCommand command);
}
