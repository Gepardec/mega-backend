package com.gepardec.mega.hexagon.monthend.domain.services;

import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MonthEndTaskCompletionTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 4);

    private final ProjectId projectId = ProjectId.generate();

    @Test
    void employeesWithAllTasksDone_shouldIncludeOnlyEmployeesWhoseTasksAreAllDone() {
        UserId allDoneEmployee = UserId.generate();
        UserId mixedEmployee = UserId.generate();
        UserId leadId = UserId.generate();

        MonthEndTask doneTaskA = task(MonthEndTaskType.EMPLOYEE_TIME_CHECK, allDoneEmployee, Set.of(allDoneEmployee))
                .complete(allDoneEmployee);
        MonthEndTask doneTaskB = task(MonthEndTaskType.LEISTUNGSNACHWEIS, allDoneEmployee, Set.of(leadId))
                .complete(leadId);
        MonthEndTask doneMixedTask = task(MonthEndTaskType.EMPLOYEE_TIME_CHECK, mixedEmployee, Set.of(mixedEmployee))
                .complete(mixedEmployee);
        MonthEndTask openMixedTask = task(MonthEndTaskType.LEISTUNGSNACHWEIS, mixedEmployee, Set.of(leadId));
        MonthEndTask projectLevelTask = task(MonthEndTaskType.ABRECHNUNG, null, Set.of(UserId.generate()))
                .completeBySystem();

        Set<UserId> result = MonthEndTaskCompletion.employeesWithAllTasksDone(
                List.of(doneTaskA, doneTaskB, doneMixedTask, openMixedTask, projectLevelTask));

        assertThat(result).containsExactly(allDoneEmployee);
    }

    @Test
    void employeesWithAllTasksDone_shouldReturnEmptySet_whenMonthHasNoTasks() {
        assertThat(MonthEndTaskCompletion.employeesWithAllTasksDone(List.of())).isEmpty();
    }

    private MonthEndTask task(MonthEndTaskType type, UserId subjectEmployeeId, Set<UserId> eligibleActorIds) {
        return MonthEndTask.create(MonthEndTaskId.generate(), MONTH, type, projectId, subjectEmployeeId, eligibleActorIds);
    }
}
