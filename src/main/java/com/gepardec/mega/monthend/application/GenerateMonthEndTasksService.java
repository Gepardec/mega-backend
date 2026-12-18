package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.GenerateMonthEndTasksCommand;
import com.gepardec.mega.monthend.application.port.inbound.GenerateMonthEndTasksUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskGenerationResult;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskKey;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.monthend.domain.services.MonthEndTaskPlanningService;
import com.gepardec.mega.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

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
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ZepProjectPort zepProjectPort;
    private final MonthEndTaskPlanningService monthEndTaskPlanningService;

    @Inject
    public GenerateMonthEndTasksService(
            MonthEndTaskRepository monthEndTaskRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ZepProjectPort zepProjectPort,
            MonthEndTaskPlanningService monthEndTaskPlanningService
    ) {
        this.monthEndTaskRepository = monthEndTaskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.zepProjectPort = zepProjectPort;
        this.monthEndTaskPlanningService = monthEndTaskPlanningService;
    }

    @Override
    public MonthEndTaskGenerationResult execute(GenerateMonthEndTasksCommand command) {
        Log.infof("Generating month-end tasks for %s", command.month());

        Set<MonthEndTaskKey> existingKeys = monthEndTaskRepository.findByMonth(command.month()).stream()
                .map(MonthEndTask::businessKey)
                .collect(Collectors.toCollection(HashSet::new));

        List<User> activeUsers = userRepository.findActiveIn(command.month());
        Map<ZepUsername, UserRef> activeUsersByUsername = activeUsers.stream()
                .map(User::toRef)
                .collect(Collectors.toMap(
                        UserRef::zepUsername,
                        Function.identity(),
                        (left, right) -> left,
                        LinkedHashMap::new
                ));

        Set<UserId> activeUserIds = activeUsersByUsername.values().stream()
                .map(UserRef::id)
                .collect(Collectors.toCollection(HashSet::new));

        Set<UserId> activeCoordinatorIds = activeUsers.stream()
                .filter(user -> user.roles().contains(Role.PROJECT_COORDINATOR))
                .map(User::id)
                .collect(Collectors.toUnmodifiableSet());
        if (activeCoordinatorIds.isEmpty()) {
            Log.errorf("No active project coordinator for %s; Leistungsnachweis tasks skipped", command.month());
        }

        List<MonthEndTask> tasksToCreate = new ArrayList<>();
        int skipped = 0;

        for (Project project : projectRepository.findActiveIn(command.month())) {
            Set<UserId> activeLeadIds = project.leads().stream()
                    .filter(activeUserIds::contains)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            Set<ZepUsername> assignedUsernames = zepProjectPort.fetchMemberUsernames(project.zepId(), command.month());
            Set<UserRef> assignedUsers = assignedUsernames.stream()
                    .map(activeUsersByUsername::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            for (MonthEndTask candidate : monthEndTaskPlanningService.planProjectTasks(
                    command.month(), project, activeLeadIds, activeCoordinatorIds, assignedUsers, !assignedUsernames.isEmpty())) {
                skipped += addTaskIfMissing(existingKeys, tasksToCreate, candidate);
            }
        }

        monthEndTaskRepository.saveAll(tasksToCreate);

        Log.infof("Generation finished for %s: created=%d skipped=%d",
                command.month(), tasksToCreate.size(), skipped);
        return new MonthEndTaskGenerationResult(command.month(), tasksToCreate.size(), skipped);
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
