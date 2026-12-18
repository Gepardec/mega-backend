package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.GenerateMonthEndTasksCommand;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskGenerationResult;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskStatus;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.monthend.domain.services.MonthEndTaskPlanningService;
import com.gepardec.mega.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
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

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GenerateMonthEndTasksServiceTest {

    private static final UserId COORDINATOR_ID = UserId.of(UUID.fromString("00000000-0000-0000-0000-0000000000c0"));

    private final YearMonth month = YearMonth.of(2026, 3);

    private MonthEndTaskRepository monthEndTaskRepository;
    private ProjectRepository projectRepository;
    private UserRepository userRepository;
    private ZepProjectPort zepProjectPort;
    private GenerateMonthEndTasksService service;

    @BeforeEach
    void setUp() {
        monthEndTaskRepository = mock(MonthEndTaskRepository.class);
        projectRepository = mock(ProjectRepository.class);
        userRepository = mock(UserRepository.class);
        zepProjectPort = mock(ZepProjectPort.class);
        service = new GenerateMonthEndTasksService(
                monthEndTaskRepository,
                projectRepository,
                userRepository,
                zepProjectPort,
                new MonthEndTaskPlanningService()
        );
    }

    @Test
    void generate_shouldCreateUnifiedTasks_whenBillableProjectHasActiveEmployeeAndLead() {
        User employee = activeUser("employee", "00000000-0000-0000-0000-000000000020");
        User lead = activeUser("lead", "00000000-0000-0000-0000-000000000021");
        Project project = activeProject(77, true, Set.of(lead.id()));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of());
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, lead, coordinator()));
        when(zepProjectPort.fetchMemberUsernames(77, month)).thenReturn(Set.of(ZepUsername.of("employee")));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.month()).isEqualTo(month);
        assertThat(result.created()).isEqualTo(4);
        assertThat(result.skipped()).isZero();

        verify(monthEndTaskRepository).saveAll(argThat(tasks -> {
            assertThat(tasks).hasSize(4);
            assertThat(tasks).extracting(MonthEndTask::type)
                    .containsExactlyInAnyOrder(
                            MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                            MonthEndTaskType.LEISTUNGSNACHWEIS,
                            MonthEndTaskType.PROJECT_LEAD_REVIEW,
                            MonthEndTaskType.ABRECHNUNG
                    );

            MonthEndTask employeeTimeCheck = tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                    .findFirst()
                    .orElseThrow();
            assertThat(employeeTimeCheck.subjectEmployeeId()).isEqualTo(employee.id());
            assertThat(employeeTimeCheck.eligibleActorIds()).containsExactly(employee.id());

            MonthEndTask leistungsnachweis = tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.LEISTUNGSNACHWEIS)
                    .findFirst()
                    .orElseThrow();
            assertThat(leistungsnachweis.subjectEmployeeId()).isEqualTo(employee.id());
            assertThat(leistungsnachweis.eligibleActorIds()).containsExactly(COORDINATOR_ID);

            MonthEndTask projectLeadReview = tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                    .findFirst()
                    .orElseThrow();
            assertThat(projectLeadReview.subjectEmployeeId()).isEqualTo(employee.id());
            assertThat(projectLeadReview.eligibleActorIds()).containsExactly(lead.id());

            MonthEndTask abrechnung = tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.ABRECHNUNG)
                    .findFirst()
                    .orElseThrow();
            assertThat(abrechnung.subjectEmployeeId()).isNull();
            assertThat(abrechnung.eligibleActorIds()).containsExactly(lead.id());
            return true;
        }));
    }

    @Test
    void generate_shouldSkipExistingBusinessKeys_whenMonthEndIsRegenerated() {
        User employee = activeUser("employee", "00000000-0000-0000-0000-000000000030");
        User lead = activeUser("lead", "00000000-0000-0000-0000-000000000031");
        Project project = activeProject(88, true, Set.of(lead.id()));

        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, lead, coordinator()));
        when(zepProjectPort.fetchMemberUsernames(88, month)).thenReturn(Set.of(ZepUsername.of("employee")));
        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of(
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        project.id(), employee.id(), Set.of(employee.id())),
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.LEISTUNGSNACHWEIS,
                        project.id(), employee.id(), Set.of(COORDINATOR_ID)),
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        project.id(), employee.id(), Set.of(lead.id())),
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.ABRECHNUNG,
                        project.id(), null, Set.of(lead.id()))
        ));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isZero();
        assertThat(result.skipped()).isEqualTo(4);
        verify(monthEndTaskRepository).saveAll(argThat(List::isEmpty));
    }

    @Test
    void generate_shouldOnlyCreateEmployeeTimeCheck_whenProjectIsNonBillableAndHasNoLead() {
        User employee = activeUser("employee", "00000000-0000-0000-0000-000000000040");
        Project project = activeProject(99, false, Set.of());

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of());
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, coordinator()));
        when(zepProjectPort.fetchMemberUsernames(99, month)).thenReturn(Set.of(ZepUsername.of("employee")));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isOne();
        assertThat(result.skipped()).isZero();
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> {
            assertThat(tasks).singleElement().satisfies(task -> {
                assertThat(task.type()).isEqualTo(MonthEndTaskType.EMPLOYEE_TIME_CHECK);
                assertThat(task.subjectEmployeeId()).isEqualTo(employee.id());
                assertThat(task.eligibleActorIds()).containsExactly(employee.id());
            });
            return true;
        }));
    }

    @Test
    void generate_shouldNotSkipEmployeeOwnedTasksForDifferentEmployeesOnSameProject() {
        User employeeA = activeUser("employee-a", Instancio.gen().text().uuid().get());
        User employeeB = activeUser("employee-b", Instancio.gen().text().uuid().get());
        User lead = activeUser("lead", Instancio.gen().text().uuid().get());
        Project project = activeProject(100, true, Set.of(lead.id()));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of());
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employeeA, employeeB, lead, coordinator()));
        when(zepProjectPort.fetchMemberUsernames(100, month))
                .thenReturn(Set.of(ZepUsername.of("employee-a"), ZepUsername.of("employee-b")));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isEqualTo(7);
        assertThat(result.skipped()).isZero();
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> {
            assertThat(tasks).hasSize(7);
            assertThat(tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK)
                    .map(MonthEndTask::subjectEmployeeId)
                    .toList())
                    .containsExactlyInAnyOrder(employeeA.id(), employeeB.id());
            assertThat(tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.LEISTUNGSNACHWEIS)
                    .map(MonthEndTask::subjectEmployeeId)
                    .toList())
                    .containsExactlyInAnyOrder(employeeA.id(), employeeB.id());
            assertThat(tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.LEISTUNGSNACHWEIS)
                    .map(MonthEndTask::eligibleActorIds)
                    .toList())
                    .allSatisfy(eligibleActors -> assertThat(eligibleActors).containsExactly(COORDINATOR_ID));
            assertThat(tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                    .map(MonthEndTask::subjectEmployeeId)
                    .toList())
                    .containsExactlyInAnyOrder(employeeA.id(), employeeB.id());
            assertThat(tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.ABRECHNUNG))
                    .singleElement()
                    .satisfies(task -> assertThat(task.eligibleActorIds()).containsExactly(lead.id()));
            return true;
        }));
    }

    @Test
    void generate_shouldNotCreateLeistungsnachweis_whenProjectIsNonBillableEvenWithActiveLead() {
        User employee = activeUser("employee", "00000000-0000-0000-0000-000000000050");
        User lead = activeUser("lead", "00000000-0000-0000-0000-000000000051");
        Project project = activeProject(101, false, Set.of(lead.id()));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of());
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, lead, coordinator()));
        when(zepProjectPort.fetchMemberUsernames(101, month)).thenReturn(Set.of(ZepUsername.of("employee")));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isEqualTo(2);
        assertThat(result.skipped()).isZero();
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> {
            assertThat(tasks).extracting(MonthEndTask::type)
                    .containsExactlyInAnyOrder(
                            MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                            MonthEndTaskType.PROJECT_LEAD_REVIEW
                    );
            assertThat(tasks.stream()
                    .filter(task -> task.type() == MonthEndTaskType.LEISTUNGSNACHWEIS))
                    .isEmpty();
            return true;
        }));
    }

    @Test
    void generate_shouldLeaveAlreadyGeneratedTasksUntouchedAndSkipLeistungsnachweisForNewcomers_whenFlagDisabledAfterGeneration() {
        User employee = activeUser("employee", "00000000-0000-0000-0000-000000000060");
        User newcomer = activeUser("newcomer", "00000000-0000-0000-0000-000000000062");
        User lead = activeUser("lead", "00000000-0000-0000-0000-000000000061");
        ProjectId projectId = ProjectId.generate();
        Project project = projectWithLeistungsnachweisDisabled(projectId, 91, Set.of(lead.id()));

        MonthEndTask existingLeistungsnachweis = MonthEndTask.create(
                MonthEndTaskId.generate(), month, MonthEndTaskType.LEISTUNGSNACHWEIS,
                projectId, employee.id(), Set.of(lead.id()));
        List<MonthEndTask> alreadyGenerated = List.of(
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        projectId, employee.id(), Set.of(employee.id())),
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        projectId, employee.id(), Set.of(lead.id())),
                existingLeistungsnachweis,
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.ABRECHNUNG,
                        projectId, null, Set.of(lead.id()))
        );

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(alreadyGenerated);
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, newcomer, lead, coordinator()));
        when(zepProjectPort.fetchMemberUsernames(91, month))
                .thenReturn(Set.of(ZepUsername.of("employee"), ZepUsername.of("newcomer")));

        service.execute(new GenerateMonthEndTasksCommand(month));

        // the newcomer gets the ungated task types, but no LEISTUNGSNACHWEIS while the flag is off
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> tasks.stream()
                .noneMatch(task -> task.type() == MonthEndTaskType.LEISTUNGSNACHWEIS)));
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> tasks.stream()
                .filter(task -> task.subjectEmployeeId() != null)
                .allMatch(task -> task.subjectEmployeeId().equals(newcomer.id()))));

        // the task generated before the flag was flipped is neither removed nor modified
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> !tasks.contains(existingLeistungsnachweis)));
        assertThat(existingLeistungsnachweis.status()).isEqualTo(MonthEndTaskStatus.OPEN);
    }

    @Test
    void generate_shouldIgnoreLeadsNotActiveInMonth() {
        User employee = activeUser("employee", "00000000-0000-0000-0000-000000000090");
        UserId inactiveLeadId = UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000091"));
        Project project = activeProject(104, true, Set.of(inactiveLeadId));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of());
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, coordinator()));
        when(zepProjectPort.fetchMemberUsernames(104, month)).thenReturn(Set.of(ZepUsername.of("employee")));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isOne();
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> tasks.size() == 1
                && tasks.getFirst().type() == MonthEndTaskType.EMPLOYEE_TIME_CHECK));
    }

    @Test
    void generate_shouldCreateOtherTasksAndSkipLeistungsnachweis_whenNoCoordinatorExists() {
        User employee = activeUser("employee", "00000000-0000-0000-0000-000000000070");
        User lead = activeUser("lead", "00000000-0000-0000-0000-000000000071");
        Project project = activeProject(102, true, Set.of(lead.id()));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of());
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, lead));
        when(zepProjectPort.fetchMemberUsernames(102, month)).thenReturn(Set.of(ZepUsername.of("employee")));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isEqualTo(3);
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> tasks.stream()
                .map(MonthEndTask::type)
                .collect(Collectors.toSet())
                .equals(Set.of(
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        MonthEndTaskType.ABRECHNUNG))));
    }

    @Test
    void generate_shouldAddOnlyMissingLeistungsnachweis_whenRerunWithCoordinator() {
        User employee = activeUser("employee", "00000000-0000-0000-0000-000000000080");
        User lead = activeUser("lead", "00000000-0000-0000-0000-000000000081");
        Project project = activeProject(103, true, Set.of(lead.id()));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of(
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        project.id(), employee.id(), Set.of(employee.id())),
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        project.id(), employee.id(), Set.of(lead.id())),
                MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.ABRECHNUNG,
                        project.id(), null, Set.of(lead.id()))
        ));
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(employee, lead, coordinator()));
        when(zepProjectPort.fetchMemberUsernames(103, month)).thenReturn(Set.of(ZepUsername.of("employee")));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isOne();
        assertThat(result.skipped()).isEqualTo(3);
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> tasks.size() == 1
                && tasks.getFirst().type() == MonthEndTaskType.LEISTUNGSNACHWEIS
                && tasks.getFirst().eligibleActorIds().equals(Set.of(COORDINATOR_ID))));
    }

    @Test
    void generate_shouldCreateNoTasks_whenBillableProjectHasNoAssignments() {
        User lead = activeUser("lead", "00000000-0000-0000-0000-000000000091");
        Project project = activeProject(104, true, Set.of(lead.id()));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of());
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(lead));
        when(zepProjectPort.fetchMemberUsernames(104, month)).thenReturn(Set.of());

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isZero();
        verify(monthEndTaskRepository).saveAll(argThat(List::isEmpty));
    }

    @Test
    void generate_shouldCreateOnlyAbrechnung_whenOnlyAssigneeIsNotAnActiveUser() {
        User lead = activeUser("lead", "00000000-0000-0000-0000-0000000000a1");
        Project project = activeProject(105, true, Set.of(lead.id()));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of());
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(lead));
        when(zepProjectPort.fetchMemberUsernames(105, month)).thenReturn(Set.of(ZepUsername.of("former-employee")));

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isOne();
        verify(monthEndTaskRepository).saveAll(argThat(tasks -> {
            assertThat(tasks).singleElement().satisfies(task -> {
                assertThat(task.type()).isEqualTo(MonthEndTaskType.ABRECHNUNG);
                assertThat(task.eligibleActorIds()).containsExactly(lead.id());
            });
            return true;
        }));
    }

    @Test
    void generate_shouldKeepExistingAbrechnung_whenRerunFindsNoAssignments() {
        User lead = activeUser("lead", "00000000-0000-0000-0000-0000000000b1");
        Project project = activeProject(106, true, Set.of(lead.id()));
        MonthEndTask existingAbrechnung = MonthEndTask.create(MonthEndTaskId.generate(), month,
                MonthEndTaskType.ABRECHNUNG, project.id(), null, Set.of(lead.id()));

        when(monthEndTaskRepository.findByMonth(month)).thenReturn(List.of(existingAbrechnung));
        when(projectRepository.findActiveIn(month)).thenReturn(List.of(project));
        when(userRepository.findActiveIn(month)).thenReturn(List.of(lead));
        when(zepProjectPort.fetchMemberUsernames(106, month)).thenReturn(Set.of());

        MonthEndTaskGenerationResult result = service.execute(new GenerateMonthEndTasksCommand(month));

        assertThat(result.created()).isZero();
        verify(monthEndTaskRepository).saveAll(argThat(List::isEmpty));
        assertThat(existingAbrechnung.status()).isEqualTo(MonthEndTaskStatus.OPEN);
    }

    private User activeUser(String username, String userId) {
        return activeUser(UserId.of(UUID.fromString(userId)), username, Role.EMPLOYEE);
    }

    private User coordinator() {
        return activeUser(COORDINATOR_ID, "coordinator", Role.PROJECT_COORDINATOR);
    }

    private User activeUser(UserId userId, String username, Role role) {
        return new User(
                userId,
                Email.of(username + "@example.com"),
                FullName.of(username, "User"),
                ZepUsername.of(username),
                null,
                new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)),
                Set.of(role)
        );
    }

    private Project activeProject(int zepId, boolean billable, Set<UserId> leadIds) {
        return new Project(
                ProjectId.generate(),
                zepId,
                "Project-" + zepId,
                LocalDate.of(2020, 1, 1),
                null,
                billable,
                billable,
                leadIds
        );
    }

    private Project projectWithLeistungsnachweisDisabled(
            ProjectId projectId,
            int zepId,
            Set<UserId> leadIds
    ) {
        return new Project(
                projectId,
                zepId,
                "Project-" + zepId,
                LocalDate.of(2020, 1, 1),
                null,
                true,
                false,
                leadIds
        );
    }
}
