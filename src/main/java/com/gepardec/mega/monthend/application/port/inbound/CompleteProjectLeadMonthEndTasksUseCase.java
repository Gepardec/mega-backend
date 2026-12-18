package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTask;

import java.util.List;

public interface CompleteProjectLeadMonthEndTasksUseCase {

    List<MonthEndTask> execute(CompleteProjectLeadMonthEndTasksCommand command);
}
