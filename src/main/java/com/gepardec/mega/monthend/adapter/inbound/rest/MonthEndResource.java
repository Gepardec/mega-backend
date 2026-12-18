package com.gepardec.mega.monthend.adapter.inbound.rest;

import com.gepardec.mega.generated.api.MonthEndApi;
import com.gepardec.mega.generated.model.CapacityDto;
import com.gepardec.mega.generated.model.CompleteProjectLeadMonthEndTasksRequestDto;
import com.gepardec.mega.generated.model.CreateClarificationRequestDto;
import com.gepardec.mega.generated.model.GenerateMonthEndPrematurelyRequestDto;
import com.gepardec.mega.generated.model.MonthEndStatusOverviewDto;
import com.gepardec.mega.generated.model.MonthEndTaskCompletionDto;
import com.gepardec.mega.generated.model.MonthEndTaskDto;
import com.gepardec.mega.generated.model.ResolveClarificationRequestDto;
import com.gepardec.mega.generated.model.UpdateClarificationTextRequestDto;
import com.gepardec.mega.monthend.application.port.inbound.CompleteEmployeeMonthEndTasksCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteEmployeeMonthEndTasksUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndTaskCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndTaskUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CompleteProjectLeadMonthEndTasksCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteProjectLeadMonthEndTasksUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.DeleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.DeleteMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.GetMonthEndStatusOverviewQuery;
import com.gepardec.mega.monthend.application.port.inbound.GetMonthEndStatusOverviewUseCase;
import com.gepardec.mega.monthend.application.port.inbound.GetPayrollMonthQuery;
import com.gepardec.mega.monthend.application.port.inbound.GetPayrollMonthUseCase;
import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationCommand;
import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndStatusOverview;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.project.application.port.inbound.GetProjectReferencesQuery;
import com.gepardec.mega.project.application.port.inbound.GetProjectReferencesUseCase;
import com.gepardec.mega.shared.adapter.inbound.rest.SharedRefRestMapper;
import com.gepardec.mega.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.shared.application.security.MegaRolesAllowed;
import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.ProjectRef;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.user.application.port.inbound.GetUserReferencesQuery;
import com.gepardec.mega.user.application.port.inbound.GetUserReferencesUseCase;
import io.quarkus.security.Authenticated;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RequestScoped
@Authenticated
public class MonthEndResource implements MonthEndApi {

    private final GetPayrollMonthUseCase getPayrollMonthUseCase;
    private final GetMonthEndStatusOverviewUseCase getMonthEndStatusOverviewUseCase;
    private final PrematureMonthEndPreparationUseCase prematureMonthEndPreparationUseCase;
    private final CreateMonthEndClarificationUseCase createMonthEndClarificationUseCase;
    private final CompleteMonthEndTaskUseCase completeMonthEndTaskUseCase;
    private final CompleteProjectLeadMonthEndTasksUseCase completeProjectLeadMonthEndTasksUseCase;
    private final CompleteEmployeeMonthEndTasksUseCase completeEmployeeMonthEndTasksUseCase;
    private final UpdateMonthEndClarificationUseCase updateMonthEndClarificationUseCase;
    private final CompleteMonthEndClarificationUseCase completeMonthEndClarificationUseCase;
    private final DeleteMonthEndClarificationUseCase deleteMonthEndClarificationUseCase;
    private final GetProjectReferencesUseCase getProjectReferencesUseCase;
    private final GetUserReferencesUseCase getUserReferencesUseCase;
    private final AuthenticatedActorContext authenticatedActorContext;
    private final MonthEndRestMapper monthEndRestMapper;
    private final SharedRefRestMapper sharedRefRestMapper;

    @Inject
    public MonthEndResource(
            GetPayrollMonthUseCase getPayrollMonthUseCase,
            GetMonthEndStatusOverviewUseCase getMonthEndStatusOverviewUseCase,
            PrematureMonthEndPreparationUseCase prematureMonthEndPreparationUseCase,
            CreateMonthEndClarificationUseCase createMonthEndClarificationUseCase,
            CompleteMonthEndTaskUseCase completeMonthEndTaskUseCase,
            CompleteProjectLeadMonthEndTasksUseCase completeProjectLeadMonthEndTasksUseCase,
            CompleteEmployeeMonthEndTasksUseCase completeEmployeeMonthEndTasksUseCase,
            UpdateMonthEndClarificationUseCase updateMonthEndClarificationUseCase,
            CompleteMonthEndClarificationUseCase completeMonthEndClarificationUseCase,
            DeleteMonthEndClarificationUseCase deleteMonthEndClarificationUseCase,
            GetProjectReferencesUseCase getProjectReferencesUseCase,
            GetUserReferencesUseCase getUserReferencesUseCase,
            AuthenticatedActorContext authenticatedActorContext,
            MonthEndRestMapper monthEndRestMapper,
            SharedRefRestMapper sharedRefRestMapper
    ) {
        this.getPayrollMonthUseCase = getPayrollMonthUseCase;
        this.getMonthEndStatusOverviewUseCase = getMonthEndStatusOverviewUseCase;
        this.prematureMonthEndPreparationUseCase = prematureMonthEndPreparationUseCase;
        this.createMonthEndClarificationUseCase = createMonthEndClarificationUseCase;
        this.completeMonthEndTaskUseCase = completeMonthEndTaskUseCase;
        this.completeProjectLeadMonthEndTasksUseCase = completeProjectLeadMonthEndTasksUseCase;
        this.completeEmployeeMonthEndTasksUseCase = completeEmployeeMonthEndTasksUseCase;
        this.updateMonthEndClarificationUseCase = updateMonthEndClarificationUseCase;
        this.completeMonthEndClarificationUseCase = completeMonthEndClarificationUseCase;
        this.deleteMonthEndClarificationUseCase = deleteMonthEndClarificationUseCase;
        this.getProjectReferencesUseCase = getProjectReferencesUseCase;
        this.getUserReferencesUseCase = getUserReferencesUseCase;
        this.authenticatedActorContext = authenticatedActorContext;
        this.monthEndRestMapper = monthEndRestMapper;
        this.sharedRefRestMapper = sharedRefRestMapper;
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getPayrollMonth(CapacityDto capacity) {
        Capacity domainCapacity = sharedRefRestMapper.toDomain(capacity);
        authenticatedActorContext.requireCapacity(domainCapacity);

        YearMonth payrollMonth = getPayrollMonthUseCase.execute(new GetPayrollMonthQuery(authenticatedActorContext.userId(), domainCapacity));

        return Response.ok(payrollMonth).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getMonthEndStatusOverview(YearMonth month, CapacityDto capacity) {
        Capacity domainCapacity = sharedRefRestMapper.toDomain(capacity);
        authenticatedActorContext.requireCapacity(domainCapacity);

        UserId actorId = authenticatedActorContext.userId();

        MonthEndStatusOverview overview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(actorId, month, domainCapacity));

        return Response.ok(toOverviewResponse(overview, actorId, domainCapacity)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response createMonthEndClarification(CreateClarificationRequestDto createClarificationRequestDto) {
        UserId actorId = authenticatedActorContext.userId();
        UserId subjectEmployeeId = createClarificationRequestDto.getSubjectEmployeeId() != null
                ? UserId.of(createClarificationRequestDto.getSubjectEmployeeId())
                : null;

        MonthEndClarification clarification = createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        createClarificationRequestDto.getMonth(),
                        ProjectId.of(createClarificationRequestDto.getProjectId()),
                        subjectEmployeeId,
                        actorId,
                        createClarificationRequestDto.getText(),
                        monthEndRestMapper.toDomain(createClarificationRequestDto.getKind())
                )
        );

        Map<UserId, UserRef> userRefs = resolveUserRefs(clarification.referencedUserIds(), clarification.month());
        return Response.status(Response.Status.CREATED)
                .entity(monthEndRestMapper.toClarificationEntry(clarification, userRefs, actorId))
                .build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response generateMonthEndPrematurely(GenerateMonthEndPrematurelyRequestDto generateMonthEndPrematurelyRequestDto) {
        UserId actorId = authenticatedActorContext.userId();

        prematureMonthEndPreparationUseCase.execute(
                new PrematureMonthEndPreparationCommand(
                        generateMonthEndPrematurelyRequestDto.getMonth(),
                        actorId,
                        generateMonthEndPrematurelyRequestDto.getClarificationText()
                )
        );

        return Response.noContent().build();
    }

    @Override
    @MegaRolesAllowed({Role.EMPLOYEE, Role.PROJECT_LEAD})
    public Response completeMonthEndTask(UUID taskId) {
        UserId actorId = authenticatedActorContext.userId();

        MonthEndTask task = completeMonthEndTaskUseCase.execute(
                new CompleteMonthEndTaskCommand(
                        MonthEndTaskId.of(taskId),
                        actorId
                )
        );

        return Response.ok(monthEndRestMapper.toDto(task)).build();
    }

    @Override
    @MegaRolesAllowed(Role.PROJECT_LEAD)
    public Response completeProjectLeadMonthEndTasks(YearMonth month, UUID projectId, CompleteProjectLeadMonthEndTasksRequestDto completeProjectLeadMonthEndTasksRequestDto) {
        UserId actorId = authenticatedActorContext.userId();

        List<MonthEndTask> tasks = completeProjectLeadMonthEndTasksUseCase.execute(
                new CompleteProjectLeadMonthEndTasksCommand(
                        month,
                        ProjectId.of(projectId),
                        monthEndRestMapper.toDomain(completeProjectLeadMonthEndTasksRequestDto.getType()),
                        actorId
                )
        );

        return Response.ok(toCompletionResponse(tasks)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response completeEmployeeMonthEndTasks(YearMonth month) {
        UserId actorId = authenticatedActorContext.userId();

        List<MonthEndTask> tasks = completeEmployeeMonthEndTasksUseCase.execute(
                new CompleteEmployeeMonthEndTasksCommand(
                        month,
                        actorId
                )
        );

        return Response.ok(toCompletionResponse(tasks)).build();
    }

    @Override
    @MegaRolesAllowed({Role.EMPLOYEE, Role.PROJECT_LEAD})
    public Response resolveMonthEndClarification(UUID clarificationId, ResolveClarificationRequestDto resolveClarificationRequestDto) {
        UserId actorId = authenticatedActorContext.userId();

        MonthEndClarification clarification = completeMonthEndClarificationUseCase.execute(
                new CompleteMonthEndClarificationCommand(
                        MonthEndClarificationId.of(clarificationId),
                        actorId,
                        resolveClarificationRequestDto.getResolutionNote()
                )
        );

        Map<UserId, UserRef> userRefs = resolveUserRefs(clarification.referencedUserIds(), clarification.month());
        return Response.ok(monthEndRestMapper.toClarificationEntry(clarification, userRefs, actorId)).build();
    }

    @Override
    @MegaRolesAllowed({Role.EMPLOYEE, Role.PROJECT_LEAD})
    public Response deleteMonthEndClarification(UUID clarificationId) {
        UserId actorId = authenticatedActorContext.userId();

        deleteMonthEndClarificationUseCase.execute(
                new DeleteMonthEndClarificationCommand(
                        MonthEndClarificationId.of(clarificationId),
                        actorId
                )
        );

        return Response.noContent().build();
    }

    @Override
    @MegaRolesAllowed({Role.EMPLOYEE, Role.PROJECT_LEAD})
    public Response updateMonthEndClarificationText(UUID clarificationId, UpdateClarificationTextRequestDto updateClarificationTextRequestDto) {
        UserId actorId = authenticatedActorContext.userId();

        MonthEndClarification clarification = updateMonthEndClarificationUseCase.execute(
                new UpdateMonthEndClarificationCommand(
                        MonthEndClarificationId.of(clarificationId),
                        actorId,
                        updateClarificationTextRequestDto.getText()
                )
        );

        Map<UserId, UserRef> userRefs = resolveUserRefs(clarification.referencedUserIds(), clarification.month());
        return Response.ok(monthEndRestMapper.toClarificationEntry(clarification, userRefs, actorId)).build();
    }

    private Map<ProjectId, ProjectRef> resolveProjectRefs(List<MonthEndTask> tasks, YearMonth month) {
        if (tasks.isEmpty()) {
            return Map.of();
        }
        Set<ProjectId> projectIds = tasks.stream()
                .map(MonthEndTask::projectId)
                .collect(Collectors.toSet());
        return getProjectReferencesUseCase.execute(new GetProjectReferencesQuery(projectIds, month)).stream()
                .collect(Collectors.toMap(ProjectRef::id, Function.identity()));
    }

    private Map<UserId, UserRef> resolveUserRefs(Set<UserId> ids, YearMonth month) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return getUserReferencesUseCase.execute(new GetUserReferencesQuery(ids, month)).stream()
                .collect(Collectors.toMap(UserRef::id, Function.identity()));
    }

    private MonthEndTaskCompletionDto toCompletionResponse(List<MonthEndTask> tasks) {
        List<MonthEndTaskDto> taskDtos = tasks.stream()
                .map(monthEndRestMapper::toDto)
                .toList();
        return new MonthEndTaskCompletionDto().completed(taskDtos);
    }

    private MonthEndStatusOverviewDto toOverviewResponse(
            MonthEndStatusOverview overview,
            UserId actorId,
            Capacity capacity
    ) {
        Map<ProjectId, ProjectRef> projectRefs = resolveProjectRefs(overview.tasks(), overview.month());
        Map<UserId, UserRef> userRefs = resolveUserRefs(overviewUserIds(overview), overview.month());
        return monthEndRestMapper.toDto(overview, projectRefs, userRefs, actorId, capacity);
    }

    private static Set<UserId> overviewUserIds(MonthEndStatusOverview overview) {
        return Stream.concat(
                overview.tasks().stream()
                        .map(MonthEndTask::subjectEmployeeId)
                        .filter(Objects::nonNull),
                overview.clarifications().stream()
                        .flatMap(clarification -> clarification.referencedUserIds().stream())
        ).collect(Collectors.toSet());
    }
}
