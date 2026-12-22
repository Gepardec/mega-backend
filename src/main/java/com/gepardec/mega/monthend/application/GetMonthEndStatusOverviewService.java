package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.GetMonthEndStatusOverviewQuery;
import com.gepardec.mega.monthend.application.port.inbound.GetMonthEndStatusOverviewUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndScope;
import com.gepardec.mega.monthend.domain.model.MonthEndStatusOverview;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
@Transactional
public class GetMonthEndStatusOverviewService implements GetMonthEndStatusOverviewUseCase {

    private final MonthEndTaskRepository monthEndTaskRepository;
    private final MonthEndClarificationRepository monthEndClarificationRepository;

    @Inject
    public GetMonthEndStatusOverviewService(
            MonthEndTaskRepository monthEndTaskRepository,
            MonthEndClarificationRepository monthEndClarificationRepository
    ) {
        this.monthEndTaskRepository = monthEndTaskRepository;
        this.monthEndClarificationRepository = monthEndClarificationRepository;
    }

    @Override
    public MonthEndStatusOverview execute(GetMonthEndStatusOverviewQuery query) {
        MonthEndScope scope = MonthEndScope.of(query.capacity(), query.actorId());
        List<MonthEndTask> tasks = monthEndTaskRepository.findTasks(query.month(), scope);
        List<MonthEndClarification> clarifications = monthEndClarificationRepository.findClarifications(query.month(), scope);
        return new MonthEndStatusOverview(query.actorId(), query.month(), tasks, clarifications);
    }
}
