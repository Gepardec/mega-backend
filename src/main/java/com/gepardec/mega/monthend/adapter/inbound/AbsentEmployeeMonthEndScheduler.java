package com.gepardec.mega.monthend.adapter.inbound;

import com.gepardec.mega.monthend.application.port.inbound.CompleteTasksForAbsentEmployeeCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteTasksForAbsentEmployeeUseCase;
import com.gepardec.mega.user.application.port.inbound.GetUsersActiveInMonthQuery;
import com.gepardec.mega.user.application.port.inbound.GetUsersActiveInMonthUseCase;
import com.gepardec.mega.user.domain.model.User;
import io.quarkus.logging.Log;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Clock;
import java.time.YearMonth;

@ApplicationScoped
public class AbsentEmployeeMonthEndScheduler {

    private final CompleteTasksForAbsentEmployeeUseCase completeTasksForAbsentEmployeeUseCase;
    private final GetUsersActiveInMonthUseCase getUsersActiveInMonthUseCase;
    private final Clock clock;

    @Inject
    public AbsentEmployeeMonthEndScheduler(
            CompleteTasksForAbsentEmployeeUseCase completeTasksForAbsentEmployeeUseCase,
            GetUsersActiveInMonthUseCase getUsersActiveInMonthUseCase,
            Clock clock
    ) {
        this.completeTasksForAbsentEmployeeUseCase = completeTasksForAbsentEmployeeUseCase;
        this.getUsersActiveInMonthUseCase = getUsersActiveInMonthUseCase;
        this.clock = clock;
    }

    @Scheduled(
            identity = "Auto-complete month-end tasks for fully absent employees at 17:00 on month end",
            cron = "0 0 17 L * ?"
    )
    void completeTasksForAbsentEmployees() {
        YearMonth month = YearMonth.now(clock);
        Log.infof("Starting absent-employee month-end auto-completion for %s", month);
        for (User activeUser : getUsersActiveInMonthUseCase.execute(new GetUsersActiveInMonthQuery(month))) {
            completeTasksForAbsentEmployeeUseCase.execute(new CompleteTasksForAbsentEmployeeCommand(activeUser.id(), month))
                    .ifPresent(result -> Log.infof(
                            "Auto-completed month-end tasks for absent employee %s in %s",
                            result.employeeId().value(),
                            result.month()
                    ));
        }
        Log.infof("Finished absent-employee month-end auto-completion for %s", month);
    }
}
