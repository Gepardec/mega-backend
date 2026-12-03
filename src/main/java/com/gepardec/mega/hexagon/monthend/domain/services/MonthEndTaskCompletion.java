package com.gepardec.mega.hexagon.monthend.domain.services;

import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskStatus;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Decides which employees have completed their month end. Only tasks with a subject employee count; project-level
 * tasks are ignored.
 */
public final class MonthEndTaskCompletion {

    private MonthEndTaskCompletion() {
    }

    public static Set<UserId> employeesWithAllTasksDone(Collection<MonthEndTask> tasks) {
        Objects.requireNonNull(tasks, "tasks must not be null");

        return tasks.stream()
                .filter(task -> task.subjectEmployeeId() != null)
                .collect(Collectors.groupingBy(MonthEndTask::subjectEmployeeId))
                .entrySet().stream()
                .filter(entry -> entry.getValue().stream().allMatch(task -> task.status() == MonthEndTaskStatus.DONE))
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }
}
