package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.GetPayrollMonthQuery;
import com.gepardec.mega.monthend.application.port.inbound.GetPayrollMonthUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndScope;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.shared.domain.model.UserId;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@ApplicationScoped
@Transactional
public class GetPayrollMonthService implements GetPayrollMonthUseCase {

    private final MonthEndTaskRepository monthEndTaskRepository;
    private final Clock clock;

    @Inject
    public GetPayrollMonthService(MonthEndTaskRepository monthEndTaskRepository, Clock clock) {
        this.monthEndTaskRepository = monthEndTaskRepository;
        this.clock = clock;
    }

    @Override
    public YearMonth execute(GetPayrollMonthQuery query) {
        return switch (query.capacity()) {
            case EMPLOYEE -> employeePayrollMonth(query.actorId());
            case CONTROLLING -> controllingPayrollMonth(query.actorId());
        };
    }

    private YearMonth employeePayrollMonth(UserId actorId) {
        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth previousMonth = currentMonth.minusMonths(1);

        if (!monthEndTaskRepository.findOpenSubjectTasks(actorId, currentMonth).isEmpty()) {
            return currentMonth;
        }

        if (monthEndTaskRepository.findOpenSubjectTasks(actorId, previousMonth).isEmpty()) {
            return currentMonth;
        }

        return previousMonth;
    }

    private YearMonth controllingPayrollMonth(UserId leadId) {
        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth previousMonth = currentMonth.minusMonths(1);

        if (monthEndTaskRepository.existsTasks(currentMonth, new MonthEndScope.LedProjects(leadId))) {
            return currentMonth;
        }

        return previousMonth;
    }
}
