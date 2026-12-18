package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTask;

import java.util.List;

public interface CompleteEmployeeMonthEndTasksUseCase {

    List<MonthEndTask> execute(CompleteEmployeeMonthEndTasksCommand command);
}
