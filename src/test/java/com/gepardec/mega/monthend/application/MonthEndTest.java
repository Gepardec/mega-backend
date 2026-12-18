package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.adapter.outbound.MonthEndTaskRepositoryAdapter;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndTaskCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndTaskUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.GenerateMonthEndTasksCommand;
import com.gepardec.mega.monthend.application.port.inbound.GenerateMonthEndTasksUseCase;
import com.gepardec.mega.monthend.application.port.inbound.GetMonthEndStatusOverviewQuery;
import com.gepardec.mega.monthend.application.port.inbound.GetMonthEndStatusOverviewUseCase;
import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationCommand;
import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndStatusOverview;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskGenerationResult;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskStatus;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.project.adapter.outbound.ProjectRepositoryAdapter;
import com.gepardec.mega.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.model.ZepProjectProfile;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.adapter.outbound.UserRepositoryAdapter;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.User;
import io.quarkus.test.InjectMock;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.instancio.Instancio;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestTransaction
@Tag("IT")
class MonthEndTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 3);

    @Inject
    GenerateMonthEndTasksUseCase generateMonthEndTasksUseCase;

    @Inject
    PrematureMonthEndPreparationUseCase prematureMonthEndPreparationUseCase;

    @Inject
    CompleteMonthEndTaskUseCase completeMonthEndTaskUseCase;

    @Inject
    CreateMonthEndClarificationUseCase createMonthEndClarificationUseCase;

    @Inject
    UpdateMonthEndClarificationUseCase updateMonthEndClarificationUseCase;

    @Inject
    CompleteMonthEndClarificationUseCase completeMonthEndClarificationUseCase;

    @Inject
    GetMonthEndStatusOverviewUseCase getMonthEndStatusOverviewUseCase;

    @Inject
    UserRepositoryAdapter userRepositoryAdapter;

    @Inject
    ProjectRepositoryAdapter projectRepositoryAdapter;

    @Inject
    MonthEndTaskRepositoryAdapter monthEndTaskRepositoryAdapter;

    @Inject
    MonthEndClarificationRepository monthEndClarificationRepository;

    @InjectMock
    ZepProjectPort zepProjectPort;

    private final User coordinator = user("coordinator", Set.of(Role.EMPLOYEE, Role.PROJECT_COORDINATOR));

    @Test
    void monthEndFlow_shouldGenerateAndCompleteEmployeeTimeCheckItems() {
        User employee = user("employee", Set.of(Role.EMPLOYEE));
        User lead = user("lead", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(701, Set.of(lead.id()));
        persistFixture(List.of(employee, lead), project, Set.of(employee.zepUsername().value()));

        MonthEndTaskGenerationResult result = generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        assertThat(result.month()).isEqualTo(MONTH);
        assertThat(result.created()).isEqualTo(4);
        assertThat(result.skipped()).isZero();

        MonthEndStatusOverview employeeOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));
        List<MonthEndTask> eligibleOpenItems = employeeOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(employee.id()))
                .toList();
        assertThat(eligibleOpenItems)
                .extracting(MonthEndTask::type)
                .containsExactly(MonthEndTaskType.EMPLOYEE_TIME_CHECK);
        assertThat(eligibleOpenItems)
                .allSatisfy(item -> {
                    assertThat(item.projectId()).isEqualTo(project.id());
                    assertThat(item.subjectEmployeeId()).isEqualTo(employee.id());
                });
        assertThat(employeeOverview.tasks())
                .filteredOn(item -> item.type() == MonthEndTaskType.LEISTUNGSNACHWEIS)
                .singleElement()
                .satisfies(item -> assertThat(item.canBeCompletedBy(employee.id())).isFalse());

        MonthEndTask employeeTimeCheck = eligibleOpenItems.stream()
                .filter(item -> item.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                .findFirst()
                .orElseThrow();

        completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(employeeTimeCheck.id(), employee.id()));

        MonthEndStatusOverview updatedOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));
        List<MonthEndTask> updatedEligibleOpenItems = updatedOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(employee.id()))
                .toList();
        assertThat(updatedEligibleOpenItems).isEmpty();
    }

    @Test
    void monthEndFlow_shouldOfferLeadsOwnReviewOnlyInControllingCapacityButStillAllowCompletion() {
        User lead = user("lead", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(712, Set.of(lead.id()));
        persistFixture(List.of(lead), project, Set.of(lead.zepUsername().value()));

        generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        MonthEndTask ownReview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(lead.id(), MONTH, Capacity.EMPLOYEE)).tasks().stream()
                .filter(item -> item.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                .findFirst()
                .orElseThrow();

        assertThat(ownReview.subjectEmployeeId()).isEqualTo(lead.id());
        assertThat(ownReview.isCompletableIn(Capacity.EMPLOYEE, lead.id())).isFalse();
        assertThat(ownReview.isCompletableIn(Capacity.CONTROLLING, lead.id())).isTrue();
        assertThat(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(lead.id(), MONTH, Capacity.CONTROLLING)).tasks())
                .extracting(MonthEndTask::id)
                .contains(ownReview.id());

        MonthEndTask completed = completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(ownReview.id(), lead.id()));

        assertThat(completed.status()).isEqualTo(MonthEndTaskStatus.DONE);
        assertThat(completed.completedBy()).isEqualTo(lead.id());
    }

    @Test
    void monthEndFlow_shouldRemoveSharedLeadChecklistItemForAllEligibleLeadsAfterCompletion() {
        User employee = user("employee", Set.of(Role.EMPLOYEE));
        User leadA = user("leadA", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadB = user("leadB", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(711, Set.of(leadA.id(), leadB.id()));
        persistFixture(List.of(employee, leadA, leadB), project, Set.of(employee.zepUsername().value()));

        MonthEndTaskGenerationResult result = generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        assertThat(result.created()).isEqualTo(4);
        assertThat(result.skipped()).isZero();

        MonthEndStatusOverview leadAOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadA.id(), MONTH, Capacity.CONTROLLING));
        MonthEndStatusOverview leadBOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadB.id(), MONTH, Capacity.CONTROLLING));
        List<MonthEndTask> leadAEligibleOpen = leadAOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(leadA.id()))
                .toList();
        List<MonthEndTask> leadBEligibleOpen = leadBOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(leadB.id()))
                .toList();

        assertThat(leadAEligibleOpen)
                .extracting(MonthEndTask::type)
                .containsExactlyInAnyOrder(
                        MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        MonthEndTaskType.ABRECHNUNG
                );
        assertThat(leadBEligibleOpen)
                .extracting(MonthEndTask::type)
                .containsExactlyInAnyOrder(
                        MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        MonthEndTaskType.ABRECHNUNG
                );

        List<MonthEndTask> coordinatorEligibleOpen = getMonthEndStatusOverviewUseCase
                .execute(new GetMonthEndStatusOverviewQuery(coordinator.id(), MONTH, Capacity.CONTROLLING)).tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(coordinator.id()))
                .toList();
        assertThat(coordinatorEligibleOpen)
                .extracting(MonthEndTask::type)
                .containsExactly(MonthEndTaskType.LEISTUNGSNACHWEIS);

        MonthEndTask leadReviewItem = leadAEligibleOpen.stream()
                .filter(item -> item.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                .findFirst()
                .orElseThrow();

        completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(leadReviewItem.id(), leadA.id()));

        MonthEndStatusOverview updatedLeadAOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadA.id(), MONTH, Capacity.CONTROLLING));
        MonthEndStatusOverview updatedLeadBOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadB.id(), MONTH, Capacity.CONTROLLING));
        List<MonthEndTask> updatedLeadAEligibleOpen = updatedLeadAOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(leadA.id()))
                .toList();
        List<MonthEndTask> updatedLeadBEligibleOpen = updatedLeadBOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(leadB.id()))
                .toList();

        assertThat(updatedLeadAEligibleOpen)
                .extracting(MonthEndTask::type)
                .containsExactly(MonthEndTaskType.ABRECHNUNG);
        assertThat(updatedLeadBEligibleOpen)
                .extracting(MonthEndTask::type)
                .containsExactly(MonthEndTaskType.ABRECHNUNG);
    }

    @Test
    void monthEndFlow_shouldPrepareOwnProjectBeforeScheduledGenerationWithoutDuplicates() {
        User employee = user("employee-self-service", Set.of(Role.EMPLOYEE));
        User lead = user("lead-self-service", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(714, Set.of(lead.id()));
        persistFixture(List.of(employee, lead), project, Set.of(employee.zepUsername().value()));

        prematureMonthEndPreparationUseCase.execute(
                new PrematureMonthEndPreparationCommand(
                        MONTH,
                        employee.id(),
                        "I am leaving before the scheduled run."
                )
        );

        List<MonthEndTask> preparedTasks = monthEndTaskRepositoryAdapter.findByMonth(MONTH);
        assertThat(preparedTasks)
                .extracting(MonthEndTask::type)
                .containsExactly(MonthEndTaskType.EMPLOYEE_TIME_CHECK);

        MonthEndTaskGenerationResult generationResult = generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));
        List<MonthEndTask> allTasks = monthEndTaskRepositoryAdapter.findByMonth(MONTH);

        assertThat(generationResult.created()).isEqualTo(3);
        assertThat(generationResult.skipped()).isOne();
        assertThat(allTasks)
                .extracting(MonthEndTask::type)
                .containsExactlyInAnyOrder(
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        MonthEndTaskType.LEISTUNGSNACHWEIS,
                        MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        MonthEndTaskType.ABRECHNUNG
                );
        assertThat(allTasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                .map(MonthEndTask::id)
                .toList())
                .containsExactlyInAnyOrderElementsOf(
                        preparedTasks.stream().map(MonthEndTask::id).toList()
                );
    }

    @Test
    void monthEndFlow_shouldKeepCompletedEmployeeTaskVisibleInStatusOverview() {
        User employee = user("employee-overview", Set.of(Role.EMPLOYEE));
        User lead = user("lead-overview", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(712, Set.of(lead.id()));
        persistFixture(List.of(employee, lead), project, Set.of(employee.zepUsername().value()));

        generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        MonthEndStatusOverview employeeOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));
        MonthEndTask employeeTimeCheck = employeeOverview.tasks().stream()
                .filter(item -> item.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                .findFirst()
                .orElseThrow();

        completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(employeeTimeCheck.id(), employee.id()));

        MonthEndStatusOverview statusOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));

        assertThat(statusOverview.tasks())
                .extracting(MonthEndTask::type, MonthEndTask::status)
                .containsExactlyInAnyOrder(
                        tuple(MonthEndTaskType.PROJECT_LEAD_REVIEW, MonthEndTaskStatus.OPEN),
                        tuple(MonthEndTaskType.EMPLOYEE_TIME_CHECK, MonthEndTaskStatus.DONE),
                        tuple(MonthEndTaskType.LEISTUNGSNACHWEIS, MonthEndTaskStatus.OPEN)
                );
        assertThat(statusOverview.tasks())
                .filteredOn(item -> item.id().equals(employeeTimeCheck.id()))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.projectId()).isEqualTo(project.id());
                    assertThat(item.subjectEmployeeId()).isNotNull();
                    assertThat(item.subjectEmployeeId()).isEqualTo(employee.id());
                    assertThat(item.canBeCompletedBy(employee.id())).isTrue();
                    assertThat(item.completedBy()).isEqualTo(employee.id());
                });
        assertThat(statusOverview.tasks())
                .filteredOn(item -> item.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.subjectEmployeeId()).isNotNull();
                    assertThat(item.subjectEmployeeId()).isEqualTo(employee.id());
                    assertThat(item.canBeCompletedBy(employee.id())).isFalse();
                    assertThat(item.completedBy()).isNull();
                });
        assertThat(statusOverview.tasks())
                .filteredOn(item -> item.type() == MonthEndTaskType.LEISTUNGSNACHWEIS)
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.subjectEmployeeId()).isEqualTo(employee.id());
                    assertThat(item.canBeCompletedBy(employee.id())).isFalse();
                    assertThat(item.completedBy()).isNull();
                });
    }

    @Test
    void monthEndFlow_shouldKeepCompletedSharedLeadTaskVisibleInStatusOverviewForEligibleLeads() {
        User employee = user("employee-shared", Set.of(Role.EMPLOYEE));
        User leadA = user("lead-shared-a", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadB = user("lead-shared-b", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(713, Set.of(leadA.id(), leadB.id()));
        persistFixture(List.of(employee, leadA, leadB), project, Set.of(employee.zepUsername().value()));

        generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        MonthEndStatusOverview leadAInitialOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadA.id(), MONTH, Capacity.CONTROLLING));
        MonthEndTask leadReviewTask = leadAInitialOverview.tasks().stream()
                .filter(item -> item.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                .findFirst()
                .orElseThrow();

        completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(leadReviewTask.id(), leadA.id()));

        MonthEndStatusOverview leadAOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadA.id(), MONTH, Capacity.CONTROLLING));
        MonthEndStatusOverview leadBOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadB.id(), MONTH, Capacity.CONTROLLING));

        assertThat(leadAOverview.tasks())
                .filteredOn(item -> item.id().equals(leadReviewTask.id()))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.status()).isEqualTo(MonthEndTaskStatus.DONE);
                    assertThat(item.projectId()).isEqualTo(project.id());
                    assertThat(item.subjectEmployeeId()).isNotNull();
                    assertThat(item.subjectEmployeeId()).isEqualTo(employee.id());
                    assertThat(item.canBeCompletedBy(leadA.id())).isTrue();
                    assertThat(item.completedBy()).isEqualTo(leadA.id());
                });
        assertThat(leadBOverview.tasks())
                .filteredOn(item -> item.id().equals(leadReviewTask.id()))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.status()).isEqualTo(MonthEndTaskStatus.DONE);
                    assertThat(item.projectId()).isEqualTo(project.id());
                    assertThat(item.subjectEmployeeId()).isNotNull();
                    assertThat(item.subjectEmployeeId()).isEqualTo(employee.id());
                    assertThat(item.canBeCompletedBy(leadB.id())).isTrue();
                    assertThat(item.completedBy()).isEqualTo(leadA.id());
                });
        assertThat(leadAOverview.tasks())
                .filteredOn(item -> item.type() == MonthEndTaskType.ABRECHNUNG)
                .singleElement()
                .satisfies(item -> assertThat(item.subjectEmployeeId()).isNull());
        assertThat(leadBOverview.tasks())
                .filteredOn(item -> item.type() == MonthEndTaskType.ABRECHNUNG)
                .singleElement()
                .satisfies(item -> assertThat(item.subjectEmployeeId()).isNull());
    }

    @Test
    void monthEndFlow_shouldExposeClarificationAndAllowPreparedTasksToCompleteBeforeScheduledGeneration() {
        User employee = user("employee-prepared", Set.of(Role.EMPLOYEE));
        User leadA = user("lead-prepared-a", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadB = user("lead-prepared-b", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project projectA = project(715, Set.of(leadA.id(), leadB.id()));
        Project projectB = project(716, Set.of(leadA.id()));
        persistFixture(
                List.of(employee, leadA, leadB),
                List.of(projectA, projectB),
                Map.of(
                        projectA.zepId(), Set.of(employee.zepUsername().value()),
                        projectB.zepId(), Set.of(employee.zepUsername().value())
                )
        );

        prematureMonthEndPreparationUseCase.execute(
                new PrematureMonthEndPreparationCommand(
                        MONTH,
                        employee.id(),
                        "I am leaving before the scheduled run."
                )
        );

        MonthEndStatusOverview employeeOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));
        MonthEndStatusOverview leadAOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadA.id(), MONTH, Capacity.CONTROLLING));
        MonthEndStatusOverview leadBOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadB.id(), MONTH, Capacity.CONTROLLING));

        List<MonthEndTask> employeeEligibleOpen = employeeOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(employee.id()))
                .toList();
        assertThat(employeeEligibleOpen)
                .extracting(MonthEndTask::type)
                .containsExactlyInAnyOrder(
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK
                );
        assertThat(employeeOverview.clarifications())
                .extracting(MonthEndClarification::projectId, MonthEndClarification::text)
                .containsExactlyInAnyOrder(
                        tuple(projectA.id(), "I am leaving before the scheduled run."),
                        tuple(projectB.id(), "I am leaving before the scheduled run.")
                );
        assertThat(leadAOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(leadA.id()))
                .toList()).isEmpty();
        assertThat(leadAOverview.clarifications())
                .extracting(MonthEndClarification::projectId)
                .containsExactlyInAnyOrder(projectA.id(), projectB.id());
        assertThat(leadBOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(leadB.id()))
                .toList()).isEmpty();
        assertThat(leadBOverview.clarifications())
                .singleElement()
                .satisfies(c -> assertThat(c.projectId()).isEqualTo(projectA.id()));

        MonthEndTask preparedEmployeeTimeCheck = employeeEligibleOpen.stream()
                .filter(item -> item.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                .findFirst()
                .orElseThrow();
        completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(preparedEmployeeTimeCheck.id(), employee.id()));

        MonthEndStatusOverview updatedEmployeeOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));
        List<MonthEndTask> updatedEligibleOpen = updatedEmployeeOverview.tasks().stream()
                .filter(item -> item.status() == MonthEndTaskStatus.OPEN && item.canBeCompletedBy(employee.id()))
                .toList();
        assertThat(updatedEligibleOpen)
                .extracting(MonthEndTask::type)
                .containsExactly(MonthEndTaskType.EMPLOYEE_TIME_CHECK);
        assertThat(updatedEmployeeOverview.clarifications())
                .extracting(MonthEndClarification::projectId)
                .containsExactlyInAnyOrder(projectA.id(), projectB.id());
    }

    @Test
    void monthEndFlow_shouldGenerateExpectedTaskCardinalityAcrossOverlappingAssignmentsAndLeadRoles() {
        User user1 = user("user1", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User user2 = user("user2", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project1 = project(721, Set.of(user1.id()));
        Project project2 = project(722, Set.of(user1.id(), user2.id()));
        persistFixture(
                List.of(user1, user2),
                List.of(project1, project2),
                Map.of(
                        project1.zepId(), Set.of(user1.zepUsername().value(), user2.zepUsername().value()),
                        project2.zepId(), Set.of(user2.zepUsername().value())
                )
        );

        MonthEndTaskGenerationResult result = generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        assertThat(result.month()).isEqualTo(MONTH);
        assertThat(result.created()).isEqualTo(11);
        assertThat(result.skipped()).isZero();

        List<MonthEndTask> tasks = monthEndTaskRepositoryAdapter.findByMonth(MONTH);
        List<MonthEndTask> project1Tasks = tasks.stream()
                .filter(task -> task.projectId().equals(project1.id()))
                .toList();
        List<MonthEndTask> project2Tasks = tasks.stream()
                .filter(task -> task.projectId().equals(project2.id()))
                .toList();
        List<MonthEndTask> employeeTimeChecks = tasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                .toList();
        List<MonthEndTask> leistungsnachweise = tasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.LEISTUNGSNACHWEIS)
                .toList();
        List<MonthEndTask> leadReviews = tasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                .toList();
        List<MonthEndTask> abrechnungen = tasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.ABRECHNUNG)
                .toList();

        assertThat(tasks).hasSize(11);
        assertThat(project1Tasks).hasSize(7);
        assertThat(project2Tasks).hasSize(4);
        assertThat(employeeTimeChecks).hasSize(3);
        assertThat(leistungsnachweise).hasSize(3);
        assertThat(leadReviews).hasSize(3);
        assertThat(abrechnungen).hasSize(2);

        assertThat(employeeTimeChecks)
                .extracting(MonthEndTask::subjectEmployeeId)
                .containsExactlyInAnyOrder(user1.id(), user2.id(), user2.id());
        assertThat(leistungsnachweise)
                .extracting(MonthEndTask::subjectEmployeeId)
                .containsExactlyInAnyOrder(user1.id(), user2.id(), user2.id());
        assertThat(leadReviews)
                .extracting(MonthEndTask::subjectEmployeeId)
                .containsExactlyInAnyOrder(user1.id(), user2.id(), user2.id());
        assertThat(abrechnungen)
                .extracting(MonthEndTask::subjectEmployeeId)
                .containsOnlyNulls();

        assertThat(leadReviews.stream()
                .filter(task -> task.projectId().equals(project1.id()))
                .toList())
                .allSatisfy(task -> assertThat(task.eligibleActorIds()).containsExactly(user1.id()));
        assertThat(leadReviews.stream()
                .filter(task -> task.projectId().equals(project2.id()))
                .toList())
                .singleElement()
                .satisfies(task -> assertThat(task.eligibleActorIds()).containsExactlyInAnyOrder(
                        user1.id(),
                        user2.id()
                ));
        assertThat(leistungsnachweise.stream()
                .filter(task -> task.projectId().equals(project1.id()))
                .toList())
                .allSatisfy(task -> assertThat(task.eligibleActorIds()).containsExactly(coordinator.id()));
        assertThat(leistungsnachweise.stream()
                .filter(task -> task.projectId().equals(project2.id()))
                .toList())
                .singleElement()
                .satisfies(task -> assertThat(task.eligibleActorIds()).containsExactly(coordinator.id()));
        assertThat(abrechnungen.stream()
                .filter(task -> task.projectId().equals(project1.id()))
                .toList())
                .singleElement()
                .satisfies(task -> assertThat(task.eligibleActorIds()).containsExactly(user1.id()));
        assertThat(abrechnungen.stream()
                .filter(task -> task.projectId().equals(project2.id()))
                .toList())
                .singleElement()
                .satisfies(task -> assertThat(task.eligibleActorIds()).containsExactlyInAnyOrder(
                        user1.id(),
                        user2.id()
                ));
    }

    @Test
    void monthEndFlow_shouldShowEmployeeCreatedClarificationUntilResolvedByLead() {
        User employee = user("employee-clarification", Set.of(Role.EMPLOYEE));
        User leadA = user("lead-clarification-a", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadB = user("lead-clarification-b", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(731, Set.of(leadA.id(), leadB.id()));
        persistFixture(List.of(employee, leadA, leadB), project, Set.of(employee.zepUsername().value()));

        generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        MonthEndClarification clarification = createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        project.id(),
                        employee.id(),
                        employee.id(),
                        "Please verify the remaining booking.",
                        MonthEndClarificationKind.CLARIFICATION
                )
        );

        MonthEndStatusOverview employeeOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));
        MonthEndStatusOverview leadAOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadA.id(), MONTH, Capacity.CONTROLLING));
        MonthEndStatusOverview leadBOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadB.id(), MONTH, Capacity.CONTROLLING));

        assertThat(employeeOverview.clarifications()).singleElement()
                .satisfies(c -> assertThat(c.id()).isEqualTo(clarification.id()));
        assertThat(leadAOverview.clarifications()).singleElement()
                .satisfies(c -> assertThat(c.id()).isEqualTo(clarification.id()));
        assertThat(leadBOverview.clarifications()).singleElement()
                .satisfies(c -> assertThat(c.id()).isEqualTo(clarification.id()));

        completeMonthEndClarificationUseCase.execute(new CompleteMonthEndClarificationCommand(clarification.id(), leadA.id(), "Handled by lead."));

        assertThat(monthEndClarificationRepository.findById(clarification.id()))
                .hasValueSatisfying(saved -> {
                    assertThat(saved.resolvedBy()).isEqualTo(leadA.id());
                    assertThat(saved.resolutionNote()).isEqualTo("Handled by lead.");
                });
    }

    @Test
    void monthEndFlow_shouldRejectNonLeadClarificationWithoutSubjectAndPersistNothing() {
        User employee = user("employee-no-subject", Set.of(Role.EMPLOYEE));
        User leadA = user("lead-no-subject-a", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadB = user("lead-no-subject-b", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(733, Set.of(leadA.id(), leadB.id()));
        persistFixture(List.of(employee, leadA, leadB), project, Set.of(employee.zepUsername().value()));

        generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        assertThatThrownBy(() -> createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        project.id(),
                        null,
                        employee.id(),
                        "Project-level attempt.",
                        null
                )
        )).isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));

        assertThat(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE)).clarifications())
                .isEmpty();
        assertThat(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(leadA.id(), MONTH, Capacity.CONTROLLING)).clarifications())
                .isEmpty();
    }

    @Test
    void monthEndFlow_shouldAllowLeadSideEditAndEmployeeResolutionWithoutBlockingTaskCompletion() {
        User employee = user("employee-resolution", Set.of(Role.EMPLOYEE));
        User leadA = user("lead-resolution-a", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadB = user("lead-resolution-b", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        Project project = project(732, Set.of(leadA.id(), leadB.id()));
        persistFixture(List.of(employee, leadA, leadB), project, Set.of(employee.zepUsername().value()));

        generateMonthEndTasksUseCase.execute(new GenerateMonthEndTasksCommand(MONTH));

        MonthEndClarification clarification = createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        project.id(),
                        employee.id(),
                        leadA.id(),
                        "Please update the supporting note.",
                        null
                )
        );

        MonthEndClarification updatedClarification = updateMonthEndClarificationUseCase.execute(
                new UpdateMonthEndClarificationCommand(
                        clarification.id(),
                        leadA.id(),
                        "Please update the supporting note before close."
                )
        );

        MonthEndStatusOverview employeeOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));
        MonthEndTask employeeTimeCheck = employeeOverview.tasks().stream()
                .filter(item -> item.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                .findFirst()
                .orElseThrow();

        completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(employeeTimeCheck.id(), employee.id()));

        MonthEndStatusOverview updatedEmployeeOverview = getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(employee.id(), MONTH, Capacity.EMPLOYEE));
        assertThat(updatedEmployeeOverview.clarifications()).singleElement()
                .satisfies(c -> {
                    assertThat(c.id()).isEqualTo(clarification.id());
                    assertThat(c.text()).isEqualTo("Please update the supporting note before close.");
                });

        completeMonthEndClarificationUseCase.execute(new CompleteMonthEndClarificationCommand(updatedClarification.id(), employee.id(), "Updated and resolved."));

        assertThat(monthEndClarificationRepository.findById(updatedClarification.id()))
                .hasValueSatisfying(saved -> assertThat(saved.resolvedBy()).isEqualTo(employee.id()));
    }

    private void persistFixture(List<User> users, Project project, Set<String> assignedUsernames) {
        persistFixture(users, List.of(project), Map.of(project.zepId(), assignedUsernames));
    }

    private void persistFixture(List<User> users, List<Project> projects, Map<Integer, Set<String>> assignedUsernamesByProject) {
        userRepositoryAdapter.saveAll(users);
        userRepositoryAdapter.saveAll(List.of(coordinator));
        projectRepositoryAdapter.saveAll(projects);
        for (Project project : projects) {
            when(zepProjectPort.fetchMemberUsernames(project.zepId(), MONTH))
                    .thenReturn(memberUsernames(assignedUsernamesByProject.getOrDefault(project.zepId(), Set.of())));
        }
    }

    private User user(String username, Set<Role> roles) {
        return new User(
                UserId.of(Instancio.create(UUID.class)),
                Email.of(username + "@example.com"),
                FullName.of("Test", "User"),
                ZepUsername.of(username),
                null,
                new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)),
                roles
        );
    }

    private Project project(int zepId, Set<UserId> leadIds) {
        return Project.create(
                ProjectId.of(Instancio.create(UUID.class)),
                new ZepProjectProfile(zepId, "Project-" + zepId, LocalDate.of(2025, 1, 1), null, true)
        ).withLeads(leadIds);
    }

    private Set<ZepUsername> memberUsernames(Set<String> assignedUsernames) {
        return assignedUsernames.stream()
                .map(ZepUsername::of)
                .collect(Collectors.toSet());
    }
}
