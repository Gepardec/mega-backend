package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationCommand;
import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.monthend.domain.services.MonthEndTaskPlanningService;
import com.gepardec.mega.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@ApplicationScoped
@Transactional
public class PrematureMonthEndPreparationService implements PrematureMonthEndPreparationUseCase {

    private final MonthEndTaskRepository monthEndTaskRepository;
    private final MonthEndTaskPlanningService monthEndTaskPlanningService;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ZepProjectPort zepProjectPort;
    private final MonthEndClarificationRepository monthEndClarificationRepository;
    private final Clock clock;

    @Inject
    public PrematureMonthEndPreparationService(
            MonthEndTaskRepository monthEndTaskRepository,
            MonthEndTaskPlanningService monthEndTaskPlanningService,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ZepProjectPort zepProjectPort,
            MonthEndClarificationRepository monthEndClarificationRepository,
            Clock clock
    ) {
        this.monthEndTaskRepository = monthEndTaskRepository;
        this.monthEndTaskPlanningService = monthEndTaskPlanningService;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.zepProjectPort = zepProjectPort;
        this.monthEndClarificationRepository = monthEndClarificationRepository;
        this.clock = clock;
    }

    @Override
    public void execute(PrematureMonthEndPreparationCommand command) {
        String requiredClarificationText = requireNonBlank(command.clarificationText());

        Map<UserId, UserRef> activeUsersById = userRepository.findActiveIn(command.month()).stream()
                .map(User::toRef)
                .collect(Collectors.toMap(
                        UserRef::id,
                        Function.identity()
                ));

        UserRef actor = activeUsersById.get(command.actorId());
        if (actor == null) {
            throw new DomainException(
                    ErrorCode.EMPLOYEE_NOT_ACTIVE,
                    "month-end employee context not found for employee %s in %s".formatted(command.actorId().value(), command.month())
            );
        }

        List<Project> relevantProjects = projectRepository.findActiveIn(command.month()).stream()
                .filter(project -> isAssignedTo(project, command.month(), actor))
                .filter(project -> !monthEndTaskRepository.existsForSubjectEmployee(command.month(), project.id(), command.actorId()))
                .toList();

        int totalTasks = 0;
        int projectsNewlyPrepared = 0;

        for (Project project : relevantProjects) {
            List<MonthEndTask> tasks = monthEndTaskPlanningService.planEmployeeOwnedTasks(command.month(), project, actor);
            tasks.forEach(monthEndTaskRepository::save);

            Set<UserId> eligibleLeadIds = project.leads().stream()
                    .filter(activeUsersById::containsKey)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (eligibleLeadIds.isEmpty()) {
                Log.warnf(
                        "Project %s has no active project lead in %s; premature month-end clarification skipped",
                        project.id().value(),
                        command.month()
                );
            } else {
                monthEndClarificationRepository.save(MonthEndClarification.create(
                        MonthEndClarificationId.generate(),
                        command.month(),
                        project.id(),
                        command.actorId(),
                        command.actorId(),
                        SourceSystem.MEGA,
                        MonthEndClarificationKind.INFO,
                        eligibleLeadIds,
                        requiredClarificationText,
                        clock.instant()
                ));
            }

            totalTasks += tasks.size();
            projectsNewlyPrepared++;
        }

        Log.infof(
                "Employee %s prematurely prepared %d tasks across %d projects for month %s",
                command.actorId().value(),
                totalTasks,
                projectsNewlyPrepared,
                command.month()
        );
    }

    private boolean isAssignedTo(Project project, YearMonth month, UserRef actor) {
        return zepProjectPort.fetchMemberUsernames(project.zepId(), month)
                .contains(actor.zepUsername());
    }

    private String requireNonBlank(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("clarificationText must not be blank");
        }
        return value;
    }
}
