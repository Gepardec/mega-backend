package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndTaskCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndTaskUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
@Transactional
public class CompleteMonthEndTaskService implements CompleteMonthEndTaskUseCase {

    private final MonthEndTaskRepository monthEndTaskRepository;

    @Inject
    public CompleteMonthEndTaskService(MonthEndTaskRepository monthEndTaskRepository) {
        this.monthEndTaskRepository = monthEndTaskRepository;
    }

    @Override
    public MonthEndTask execute(CompleteMonthEndTaskCommand command) {
        MonthEndTask task = monthEndTaskRepository.findById(command.taskId())
                .orElseThrow(() -> new DomainException(
                        ErrorCode.TASK_NOT_FOUND,
                        "month-end task not found: " + command.taskId().value()
                ));

        MonthEndTask completedTask = task.complete(command.actorId());
        if (!completedTask.equals(task)) {
            monthEndTaskRepository.save(completedTask);
            Log.infof("Task %s completed by actor %s", command.taskId().value(), command.actorId().value());
        }

        return completedTask;
    }
}
