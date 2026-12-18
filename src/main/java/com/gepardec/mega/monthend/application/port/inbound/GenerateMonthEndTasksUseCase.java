package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTaskGenerationResult;

public interface GenerateMonthEndTasksUseCase {

    MonthEndTaskGenerationResult execute(GenerateMonthEndTasksCommand command);
}
