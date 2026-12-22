package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationCommand;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.monthend.domain.services.MonthEndTaskPlanningService;
import com.gepardec.mega.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PrematureMonthEndPreparationServiceTest {

    private final YearMonth month = YearMonth.of(2026, 3);
    private final UserId employeeId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadAId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadBId = UserId.of(Instancio.create(UUID.class));
    private final UserId inactiveLeadId = UserId.of(Instancio.create(UUID.class));

    private MonthEndTaskRepository monthEndTaskRepository;
    private MonthEndClarificationRepository monthEndClarificationRepository;
    private ProjectRepository projectRepository;
    private UserRepository userRepository;
    private ZepProjectPort zepProjectPort;
    private PrematureMonthEndPreparationService service;

    @BeforeEach
    void setUp() {
        monthEndTaskRepository = mock(MonthEndTaskRepository.class);
        monthEndClarificationRepository = mock(MonthEndClarificationRepository.class);
        projectRepository = mock(ProjectRepository.class);
        userRepository = mock(UserRepository.class);
        zepProjectPort = mock(ZepProjectPort.class);
        Clock clock = Clock.fixed(Instant.parse("2026-03-30T12:00:00Z"), ZoneOffset.UTC);
        service = new PrematureMonthEndPreparationService(
                monthEndTaskRepository,
                new MonthEndTaskPlanningService(),
                projectRepository,
                userRepository,
                zepProjectPort,
                monthEndClarificationRepository,
                clock
        );
    }

    @Test
    void prepare_shouldFanOutAcrossAssignedProjectsSkipExistingContextsAndCreateClarifications() {
        User employee = activeUser(employeeId, "employee");
        User leadA = activeUser(leadAId, "lead-a");
        User leadB = activeUser(leadBId, "lead-b");
        Project billableProject = project(101, true, leadAId, inactiveLeadId);
        Project nonBillableProject = project(102, false, leadBId);
        Project alreadyPreparedProject = project(103, true, leadAId);
        Project unassignedProject = project(104, true, leadAId);

        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, leadA, leadB));
        when(projectRepository.findActiveIn(month))
                .thenReturn(List.of(billableProject, nonBillableProject, alreadyPreparedProject, unassignedProject));
        when(zepProjectPort.fetchMemberUsernames(101, month)).thenReturn(Set.of(ZepUsername.of("employee")));
        when(zepProjectPort.fetchMemberUsernames(102, month)).thenReturn(Set.of(ZepUsername.of("employee")));
        when(zepProjectPort.fetchMemberUsernames(103, month)).thenReturn(Set.of(ZepUsername.of("employee")));
        when(zepProjectPort.fetchMemberUsernames(104, month)).thenReturn(Set.of(ZepUsername.of("someone-else")));
        when(monthEndTaskRepository.existsForSubjectEmployee(month, billableProject.id(), employeeId)).thenReturn(false);
        when(monthEndTaskRepository.existsForSubjectEmployee(month, nonBillableProject.id(), employeeId)).thenReturn(false);
        when(monthEndTaskRepository.existsForSubjectEmployee(month, alreadyPreparedProject.id(), employeeId)).thenReturn(true);

        service.execute(new PrematureMonthEndPreparationCommand(month, employeeId, "Vacation."));

        ArgumentCaptor<MonthEndTask> taskCaptor = ArgumentCaptor.forClass(MonthEndTask.class);
        verify(monthEndTaskRepository, times(2)).save(taskCaptor.capture());
        assertThat(taskCaptor.getAllValues())
                .extracting(MonthEndTask::projectId, MonthEndTask::type, MonthEndTask::subjectEmployeeId)
                .containsExactly(
                        tuple(billableProject.id(), MonthEndTaskType.EMPLOYEE_TIME_CHECK, employeeId),
                        tuple(nonBillableProject.id(), MonthEndTaskType.EMPLOYEE_TIME_CHECK, employeeId)
                );

        ArgumentCaptor<MonthEndClarification> clarificationCaptor =
                ArgumentCaptor.forClass(MonthEndClarification.class);
        verify(monthEndClarificationRepository, times(2)).save(clarificationCaptor.capture());
        assertThat(clarificationCaptor.getAllValues())
                .extracting(MonthEndClarification::projectId, MonthEndClarification::text)
                .containsExactly(
                        tuple(billableProject.id(), "Vacation."),
                        tuple(nonBillableProject.id(), "Vacation.")
                );
        assertThat(clarificationCaptor.getAllValues())
                .filteredOn(clarification -> clarification.projectId().equals(billableProject.id()))
                .singleElement()
                .satisfies(clarification -> {
                    assertThat(clarification.subjectEmployeeId()).isEqualTo(employeeId);
                    assertThat(clarification.createdBy()).isEqualTo(employeeId);
                    assertThat(clarification.kind()).isEqualTo(MonthEndClarificationKind.INFO);
                    assertThat(clarification.status()).isNull();
                    assertThat(clarification.eligibleProjectLeadIds()).containsExactly(leadAId);
                });
        assertThat(clarificationCaptor.getAllValues())
                .filteredOn(clarification -> clarification.projectId().equals(nonBillableProject.id()))
                .singleElement()
                .satisfies(clarification -> assertThat(clarification.eligibleProjectLeadIds()).containsExactly(leadBId));
        verify(monthEndTaskRepository, never()).existsForSubjectEmployee(month, unassignedProject.id(), employeeId);
    }

    @Test
    void prepare_shouldPrepareTasksWithoutClarification_whenProjectHasNoActiveLead() {
        User employee = activeUser(employeeId, "employee");
        Project projectWithInactiveLead = project(101, true, inactiveLeadId);
        Project projectWithoutLeads = project(102, true);

        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee));
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(projectWithInactiveLead, projectWithoutLeads));
        when(zepProjectPort.fetchMemberUsernames(101, month)).thenReturn(Set.of(ZepUsername.of("employee")));
        when(zepProjectPort.fetchMemberUsernames(102, month)).thenReturn(Set.of(ZepUsername.of("employee")));

        service.execute(new PrematureMonthEndPreparationCommand(month, employeeId, "Vacation."));

        ArgumentCaptor<MonthEndTask> taskCaptor = ArgumentCaptor.forClass(MonthEndTask.class);
        verify(monthEndTaskRepository, times(2)).save(taskCaptor.capture());
        assertThat(taskCaptor.getAllValues())
                .extracting(MonthEndTask::projectId, MonthEndTask::type)
                .containsExactly(
                        tuple(projectWithInactiveLead.id(), MonthEndTaskType.EMPLOYEE_TIME_CHECK),
                        tuple(projectWithoutLeads.id(), MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                );
        verifyNoInteractions(monthEndClarificationRepository);
    }

    @Test
    void prepare_shouldThrow_whenActorIsNotActiveInMonth() {
        when(userRepository.findActiveIn(month)).thenReturn(List.of(activeUser(leadAId, "lead-a")));

        assertThatThrownBy(() -> service.execute(new PrematureMonthEndPreparationCommand(month, employeeId, "Vacation.")))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ACTIVE))
                .hasMessageContaining(employeeId.value().toString());

        verifyNoInteractions(
                projectRepository,
                zepProjectPort,
                monthEndTaskRepository,
                monthEndClarificationRepository
        );
    }

    private Project project(int zepId, boolean billable, UserId... leadIds) {
        return new Project(
                ProjectId.of(Instancio.create(UUID.class)),
                zepId,
                "Project-" + zepId,
                LocalDate.of(2020, 1, 1),
                null,
                billable,
                billable,
                Set.of(leadIds)
        );
    }

    private User activeUser(UserId id, String username) {
        return new User(
                id,
                Email.of(username + "@example.com"),
                FullName.of("Test", username),
                ZepUsername.of(username),
                null,
                new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)),
                Set.of(Role.EMPLOYEE)
        );
    }
}
