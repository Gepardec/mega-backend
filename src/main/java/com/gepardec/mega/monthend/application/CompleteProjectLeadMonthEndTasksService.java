package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.CompleteProjectLeadMonthEndTasksCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteProjectLeadMonthEndTasksUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
@Transactional
public class CompleteProjectLeadMonthEndTasksService implements CompleteProjectLeadMonthEndTasksUseCase {

    private final MonthEndTaskRepository monthEndTaskRepository;

    @Inject
    public CompleteProjectLeadMonthEndTasksService(MonthEndTaskRepository monthEndTaskRepository) {
        this.monthEndTaskRepository = monthEndTaskRepository;
    }

    @Override
    public List<MonthEndTask> execute(CompleteProjectLeadMonthEndTasksCommand command) {
        if (!command.type().isProjectLeadBulkCompletable()) {
            throw new DomainException(
                    ErrorCode.TASK_TYPE_NOT_BULK_COMPLETABLE,
                    "task type %s cannot be bulk completed by a project lead".formatted(command.type().name())
            );
        }
        if (!monthEndTaskRepository.existsEligibleTaskOfType(command.month(), command.projectId(), command.type(), command.actorId())) {
            throw new DomainException(ErrorCode.FORBIDDEN, "actor not authorized: " + command.actorId().value());
        }

        List<MonthEndTask> completedTasks = monthEndTaskRepository.findOpenProjectTasksOfType(command.month(), command.projectId(), command.type())
                .stream()
                .filter(task -> task.isOpen() && task.canBeCompletedBy(command.actorId()))
                .map(task -> task.complete(command.actorId()))
                .toList();

        monthEndTaskRepository.saveAll(completedTasks);

        Log.infof("Completed %d month-end tasks for month %s, project %s, type %s by actor %s",
                completedTasks.size(), command.month(), command.projectId().value(), command.type().name(), command.actorId().value());

        return completedTasks;
    }
}
