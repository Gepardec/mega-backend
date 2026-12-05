package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTaskGenerationResult;

import java.time.YearMonth;

public interface GenerateMonthEndTasksUseCase {

    MonthEndTaskGenerationResult execute(YearMonth month);
}
