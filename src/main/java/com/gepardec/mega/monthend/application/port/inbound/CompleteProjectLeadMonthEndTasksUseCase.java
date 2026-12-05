package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.List;

public interface CompleteProjectLeadMonthEndTasksUseCase {

    List<MonthEndTask> execute(YearMonth month, ProjectId projectId, MonthEndTaskType type, UserId actorId);
}
