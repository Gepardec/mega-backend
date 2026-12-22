package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.CompleteEmployeeMonthEndTasksCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteEmployeeMonthEndTasksUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
@Transactional
public class CompleteEmployeeMonthEndTasksService implements CompleteEmployeeMonthEndTasksUseCase {

    private final MonthEndTaskRepository monthEndTaskRepository;

    @Inject
    public CompleteEmployeeMonthEndTasksService(MonthEndTaskRepository monthEndTaskRepository) {
        this.monthEndTaskRepository = monthEndTaskRepository;
    }

    @Override
    public List<MonthEndTask> execute(CompleteEmployeeMonthEndTasksCommand command) {
        List<MonthEndTask> completedTasks = monthEndTaskRepository.findOpenSubjectTasks(command.actorId(), command.month())
                .stream()
                .filter(task -> task.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                .filter(task -> task.isOpen() && task.canBeCompletedBy(command.actorId()))
                .map(task -> task.complete(command.actorId()))
                .toList();

        monthEndTaskRepository.saveAll(completedTasks);

        Log.infof("Completed %d time-check tasks for employee %s in month %s",
                completedTasks.size(), command.actorId().value(), command.month());

        return completedTasks;
    }
}
