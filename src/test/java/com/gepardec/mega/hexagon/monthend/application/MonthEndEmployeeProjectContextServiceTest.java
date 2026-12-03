package com.gepardec.mega.hexagon.monthend.application;

import com.gepardec.mega.hexagon.monthend.application.port.outbound.MonthEndProjectAssignmentPort;
import com.gepardec.mega.hexagon.monthend.domain.error.MonthEndEmployeeContextNotFoundException;
import com.gepardec.mega.hexagon.monthend.domain.error.MonthEndEmployeeNotAssignedToProjectException;
import com.gepardec.mega.hexagon.monthend.domain.error.MonthEndProjectContextNotFoundException;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndEmployeeProjectContext;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndProjectContext;
import com.gepardec.mega.hexagon.project.domain.model.Project;
import com.gepardec.mega.hexagon.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.hexagon.shared.domain.SystemActor;
import com.gepardec.mega.hexagon.shared.domain.model.FullName;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import com.gepardec.mega.hexagon.shared.domain.model.Role;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MonthEndEmployeeProjectContextServiceTest {

    private static final LocalDate EMPLOYED_SINCE = LocalDate.of(2020, 1, 1);

    private final YearMonth month = YearMonth.of(2026, 3);
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
    private final UserId employeeId = UserId.of(Instancio.create(UUID.class));
    private final UserId activeLeadId = UserId.of(Instancio.create(UUID.class));
    private final UserId inactiveLeadId = UserId.of(Instancio.create(UUID.class));

    private ProjectRepository projectRepository;
    private UserRepository userRepository;
    private MonthEndProjectAssignmentPort monthEndProjectAssignmentPort;
    private MonthEndEmployeeProjectContextService service;

    @BeforeEach
    void setUp() {
        projectRepository = mock(ProjectRepository.class);
        userRepository = mock(UserRepository.class);
        monthEndProjectAssignmentPort = mock(MonthEndProjectAssignmentPort.class);
        service = new MonthEndEmployeeProjectContextService(
                new MonthEndProjectContextService(projectRepository, userRepository),
                userRepository,
                monthEndProjectAssignmentPort
        );
    }

    @Test
    void resolve_shouldReturnContextWithOnlyActiveProjectLeads_whenProjectAndEmployeeContextAreValid() {
        Project project = activeProject(Set.of(activeLeadId, inactiveLeadId));
        User employee = activeUser(employeeId, "employee");
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByIds(Set.of(activeLeadId, inactiveLeadId)))
                .thenReturn(List.of(activeUser(activeLeadId, "lead-active"), inactiveUser(inactiveLeadId, "lead-inactive")));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(monthEndProjectAssignmentPort.findAssignedUsernames(project.zepId(), month))
                .thenReturn(Set.of("employee"));

        MonthEndEmployeeProjectContext result = service.resolve(month, projectId, employeeId);

        assertThat(result.project()).isEqualTo(project);
        assertThat(result.subjectEmployee()).isEqualTo(employee.toRef());
        assertThat(result.eligibleProjectLeadIds()).containsExactly(activeLeadId);
    }

    @Test
    void resolve_shouldThrow_whenProjectIsMissingOrInactiveInMonth() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resolve(month, projectId, employeeId))
                .isInstanceOf(MonthEndProjectContextNotFoundException.class)
                .hasMessageContaining("project context not found");
    }

    @Test
    void resolve_shouldThrow_whenSubjectEmployeeIsNotActiveInMonth() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(activeProject(Set.of(activeLeadId))));
        when(userRepository.findByIds(Set.of(activeLeadId))).thenReturn(List.of(activeUser(activeLeadId, "lead-active")));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(inactiveUser(employeeId, "employee")));

        assertThatThrownBy(() -> service.resolve(month, projectId, employeeId))
                .isInstanceOf(MonthEndEmployeeContextNotFoundException.class)
                .hasMessageContaining("employee context not found");
    }

    @Test
    void resolve_shouldThrow_whenEmployeeIsNotAssignedToProject() {
        Project project = activeProject(Set.of(activeLeadId));
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByIds(Set.of(activeLeadId))).thenReturn(List.of(activeUser(activeLeadId, "lead-active")));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(activeUser(employeeId, "employee")));
        when(monthEndProjectAssignmentPort.findAssignedUsernames(project.zepId(), month))
                .thenReturn(Set.of("someone-else"));

        assertThatThrownBy(() -> service.resolve(month, projectId, employeeId))
                .isInstanceOf(MonthEndEmployeeNotAssignedToProjectException.class)
                .hasMessageContaining("not assigned");
    }

    @Test
    void resolveWithProjectContext_shouldReuseProjectAndLeads_whenSubjectIsActiveAndAssigned() {
        Project project = activeProject(Set.of(activeLeadId));
        User employee = activeUser(employeeId, "employee");
        MonthEndProjectContext projectContext = new MonthEndProjectContext(month, project, Set.of(activeLeadId));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(monthEndProjectAssignmentPort.findAssignedUsernames(project.zepId(), month))
                .thenReturn(Set.of("employee"));

        MonthEndEmployeeProjectContext result = service.resolve(projectContext, employeeId);

        assertThat(result.project()).isEqualTo(project);
        assertThat(result.subjectEmployee()).isEqualTo(employee.toRef());
        assertThat(result.eligibleProjectLeadIds()).containsExactly(activeLeadId);
        verifyNoInteractions(projectRepository);
        verify(userRepository, never()).findByIds(any());
    }

    @Test
    void resolveWithProjectContext_shouldThrow_whenSubjectIsNotActiveInMonth() {
        MonthEndProjectContext projectContext = new MonthEndProjectContext(month, activeProject(Set.of(activeLeadId)), Set.of(activeLeadId));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(inactiveUser(employeeId, "employee")));

        assertThatThrownBy(() -> service.resolve(projectContext, employeeId))
                .isInstanceOf(MonthEndEmployeeContextNotFoundException.class);
    }

    @Test
    void resolveWithProjectContext_shouldThrow_whenSubjectIsUnknown() {
        MonthEndProjectContext projectContext = new MonthEndProjectContext(month, activeProject(Set.of(activeLeadId)), Set.of(activeLeadId));
        when(userRepository.findById(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resolve(projectContext, employeeId))
                .isInstanceOf(MonthEndEmployeeContextNotFoundException.class);
    }

    @Test
    void resolveWithProjectContext_shouldThrow_whenSubjectIsSystemActor() {
        MonthEndProjectContext projectContext = new MonthEndProjectContext(month, activeProject(Set.of(activeLeadId)), Set.of(activeLeadId));
        User systemActor = new User(SystemActor.USER_ID, null, FullName.of("MEGA", "System"), null, null,
                new EmploymentPeriods(List.of()), Set.of(Role.SYSTEM));
        when(userRepository.findById(SystemActor.USER_ID)).thenReturn(Optional.of(systemActor));

        assertThatThrownBy(() -> service.resolve(projectContext, SystemActor.USER_ID))
                .isInstanceOf(MonthEndEmployeeContextNotFoundException.class);
    }

    @Test
    void resolveWithProjectContext_shouldThrow_whenSubjectIsNotAssignedToProject() {
        Project project = activeProject(Set.of(activeLeadId));
        MonthEndProjectContext projectContext = new MonthEndProjectContext(month, project, Set.of(activeLeadId));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(activeUser(employeeId, "employee")));
        when(monthEndProjectAssignmentPort.findAssignedUsernames(project.zepId(), month)).thenReturn(Set.of("someone-else"));

        assertThatThrownBy(() -> service.resolve(projectContext, employeeId))
                .isInstanceOf(MonthEndEmployeeNotAssignedToProjectException.class);
    }

    private Project activeProject(Set<UserId> leads) {
        return new Project(projectId, 77, "Project-77", EMPLOYED_SINCE, null, true, true, leads);
    }

    private static User activeUser(UserId userId, String username) {
        return user(userId, username, null);
    }

    private static User inactiveUser(UserId userId, String username) {
        return user(userId, username, LocalDate.of(2026, 2, 28));
    }

    private static User user(UserId userId, String username, LocalDate employmentEnd) {
        return Instancio.of(User.class)
                .set(field(User::id), userId)
                .set(field(User::zepUsername), ZepUsername.of(username))
                .set(field(User::roles), Set.of(Role.EMPLOYEE))
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(EMPLOYED_SINCE, employmentEnd)))
                .create();
    }
}
