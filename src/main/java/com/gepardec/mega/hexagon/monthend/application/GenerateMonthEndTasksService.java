package com.gepardec.mega.hexagon.monthend.application;

import com.gepardec.mega.hexagon.monthend.application.port.inbound.GenerateMonthEndTasksUseCase;
import com.gepardec.mega.hexagon.monthend.application.port.outbound.MonthEndProjectAssignmentPort;
import com.gepardec.mega.hexagon.monthend.application.port.outbound.MonthEndProjectSnapshotPort;
import com.gepardec.mega.hexagon.monthend.application.port.outbound.MonthEndUserSnapshotPort;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndProjectSnapshot;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskGenerationResult;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskKey;
import com.gepardec.mega.hexagon.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.hexagon.monthend.domain.services.MonthEndTaskPlanningService;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@ApplicationScoped
@Transactional
public class GenerateMonthEndTasksService implements GenerateMonthEndTasksUseCase {

    private final MonthEndTaskRepository monthEndTaskRepository;
    private final MonthEndProjectSnapshotPort monthEndProjectSnapshotPort;
    private final MonthEndUserSnapshotPort monthEndUserSnapshotPort;
    private final MonthEndProjectAssignmentPort monthEndProjectAssignmentPort;
    private final MonthEndTaskPlanningService monthEndTaskPlanningService;

    @Inject
    public GenerateMonthEndTasksService(
            MonthEndTaskRepository monthEndTaskRepository,
            MonthEndProjectSnapshotPort monthEndProjectSnapshotPort,
            MonthEndUserSnapshotPort monthEndUserSnapshotPort,
            MonthEndProjectAssignmentPort monthEndProjectAssignmentPort,
            MonthEndTaskPlanningService monthEndTaskPlanningService
    ) {
        this.monthEndTaskRepository = monthEndTaskRepository;
        this.monthEndProjectSnapshotPort = monthEndProjectSnapshotPort;
        this.monthEndUserSnapshotPort = monthEndUserSnapshotPort;
        this.monthEndProjectAssignmentPort = monthEndProjectAssignmentPort;
        this.monthEndTaskPlanningService = monthEndTaskPlanningService;
    }

    @Override
    public MonthEndTaskGenerationResult generate(YearMonth month) {
        Objects.requireNonNull(month, "month must not be null");
        Log.infof("Generating month-end tasks for %s", month);

        Set<MonthEndTaskKey> existingKeys = monthEndTaskRepository.findByMonth(month).stream()
                .map(MonthEndTask::businessKey)
                .collect(Collectors.toCollection(HashSet::new));

        Map<String, UserRef> activeUsersByUsername = monthEndUserSnapshotPort.findActiveIn(month).stream()
                .collect(Collectors.toMap(
                        user -> user.zepUsername().value(),
                        Function.identity(),
                        (left, right) -> left,
                        LinkedHashMap::new
                ));

        Set<UserId> activeUserIds = activeUsersByUsername.values().stream()
                .map(UserRef::id)
                .collect(Collectors.toCollection(HashSet::new));

        Set<UserId> activeCoordinatorIds = monthEndUserSnapshotPort.findActiveCoordinatorIdsIn(month);
        if (activeCoordinatorIds.isEmpty()) {
            Log.errorf("No active project coordinator for %s; Leistungsnachweis tasks skipped", month);
        }

        List<MonthEndTask> tasksToCreate = new ArrayList<>();
        int skipped = 0;

        for (MonthEndProjectSnapshot project : monthEndProjectSnapshotPort.findActiveIn(month)) {
            Set<UserId> activeLeadIds = project.leadIds().stream()
                    .filter(activeUserIds::contains)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            Set<String> assignedUsernames = monthEndProjectAssignmentPort.findAssignedUsernames(project.zepId(), month);
            Set<UserRef> assignedUsers = assignedUsernames.stream()
                    .map(activeUsersByUsername::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            for (MonthEndTask candidate : monthEndTaskPlanningService.planProjectTasks(
                    month, project, activeLeadIds, activeCoordinatorIds, assignedUsers, !assignedUsernames.isEmpty())) {
                skipped += addTaskIfMissing(existingKeys, tasksToCreate, candidate);
            }
        }

        monthEndTaskRepository.saveAll(tasksToCreate);

        Log.infof("Generation finished for %s: created=%d skipped=%d",
                month, tasksToCreate.size(), skipped);
        return new MonthEndTaskGenerationResult(month, tasksToCreate.size(), skipped);
    }

    private int addTaskIfMissing(
            Set<MonthEndTaskKey> existingKeys,
            List<MonthEndTask> tasksToCreate,
            MonthEndTask candidate
    ) {
        if (!existingKeys.add(candidate.businessKey())) {
            return 1;
        }
        tasksToCreate.add(candidate);
        return 0;
    }
}
