package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.AbsentEmployeeAutoCompletion;
import com.gepardec.mega.monthend.application.port.inbound.CompleteTasksForAbsentEmployeeCommand;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskStatus;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.worktime.domain.model.Absence;
import com.gepardec.mega.worktime.domain.model.AbsenceType;
import com.gepardec.mega.worktime.domain.model.Absences;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompleteTasksForAbsentEmployeeServiceTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 3);
    private static final Instant NOW = Instant.parse("2026-03-31T16:00:00Z");

    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");

    private final UserId employeeId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadA = UserId.of(Instancio.create(UUID.class));
    private final UserId leadB = UserId.of(Instancio.create(UUID.class));
    private final ProjectId projectA = ProjectId.of(Instancio.create(UUID.class));
    private final ProjectId projectB = ProjectId.of(Instancio.create(UUID.class));

    @Mock
    private UserRepository userRepository;

    @Mock
    private ZepAbsencePort zepAbsencePort;

    @Mock
    private MonthEndTaskRepository monthEndTaskRepository;

    @Mock
    private MonthEndClarificationRepository monthEndClarificationRepository;

    private CompleteTasksForAbsentEmployeeService service;

    @BeforeEach
    void setUp() {
        service = new CompleteTasksForAbsentEmployeeService(
                userRepository,
                zepAbsencePort,
                monthEndTaskRepository,
                monthEndClarificationRepository,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void complete_shouldCompleteOpenTasksAndCreateOneClarificationPerProject_whenEmployeeFullyAbsent() {
        List<MonthEndTask> openTasks = List.of(
                employeeTask(projectA),
                leadReviewTask(projectA, Set.of(leadA)),
                employeeTask(projectB),
                leadReviewTask(projectB, Set.of(leadB))
        );
        givenEmployeeWithAbsences(vacationOnEveryWorkingDay());
        when(monthEndTaskRepository.findOpenSubjectTasks(employeeId, MONTH)).thenReturn(openTasks);

        Optional<AbsentEmployeeAutoCompletion> result = service.execute(new CompleteTasksForAbsentEmployeeCommand(employeeId, MONTH));

        assertThat(result).hasValue(new AbsentEmployeeAutoCompletion(employeeId, MONTH));
        ArgumentCaptor<List<MonthEndTask>> tasksCaptor = ArgumentCaptor.forClass(List.class);
        verify(monthEndTaskRepository).saveAll(tasksCaptor.capture());
        assertThat(tasksCaptor.getValue()).hasSize(4)
                .allSatisfy(task -> {
                    assertThat(task.status()).isEqualTo(MonthEndTaskStatus.DONE);
                    assertThat(task.completedBy()).isEqualTo(SystemActor.USER_ID);
                });

        ArgumentCaptor<MonthEndClarification> clarificationCaptor =
                ArgumentCaptor.forClass(MonthEndClarification.class);
        verify(monthEndClarificationRepository, times(2)).save(clarificationCaptor.capture());
        assertThat(clarificationCaptor.getAllValues())
                .extracting(MonthEndClarification::projectId)
                .containsExactlyInAnyOrder(projectA, projectB);
        assertThat(clarificationCaptor.getAllValues())
                .allSatisfy(clarification -> {
                    assertThat(clarification.createdBy()).isEqualTo(SystemActor.USER_ID);
                    assertThat(clarification.kind()).isEqualTo(MonthEndClarificationKind.CLARIFICATION);
                    assertThat(clarification.text()).isEqualTo(CompleteTasksForAbsentEmployeeService.SYSTEM_CLARIFICATION_TEXT);
                    assertThat(clarification.createdAt()).isEqualTo(NOW);
                });
    }

    @Test
    void complete_shouldReturnEmptyAndModifyNothing_whenEmployeePartiallyAbsent() {
        List<Absence> partialAbsences = vacationOnEveryWorkingDay().stream()
                .limit(workingDays().size() - 1L)
                .toList();
        givenEmployeeWithAbsences(partialAbsences);

        Optional<AbsentEmployeeAutoCompletion> result = service.execute(new CompleteTasksForAbsentEmployeeCommand(employeeId, MONTH));

        assertThat(result).isEmpty();
        verifyNoInteractions(monthEndTaskRepository, monthEndClarificationRepository);
    }

    @Test
    void complete_shouldReturnEmpty_whenNoOpenTasksExist() {
        givenEmployeeWithAbsences(vacationOnEveryWorkingDay());
        when(monthEndTaskRepository.findOpenSubjectTasks(employeeId, MONTH)).thenReturn(List.of());

        Optional<AbsentEmployeeAutoCompletion> result = service.execute(new CompleteTasksForAbsentEmployeeCommand(employeeId, MONTH));

        assertThat(result).isEmpty();
        verify(monthEndTaskRepository, never()).saveAll(any());
        verifyNoInteractions(monthEndClarificationRepository);
    }

    @Test
    void complete_shouldReturnEmptyAndModifyNothing_whenOnlyHomeOfficeEveryWorkingDay() {
        givenEmployeeWithAbsences(workingDays().stream()
                .map(day -> new Absence(day, AbsenceType.HOME_OFFICE, true))
                .toList());

        Optional<AbsentEmployeeAutoCompletion> result = service.execute(new CompleteTasksForAbsentEmployeeCommand(employeeId, MONTH));

        assertThat(result).isEmpty();
        verifyNoInteractions(monthEndTaskRepository, monthEndClarificationRepository);
    }

    @Test
    void complete_shouldReturnEmptyAndModifyNothing_whenUnapprovedVacationEveryWorkingDay() {
        givenEmployeeWithAbsences(workingDays().stream()
                .map(day -> new Absence(day, AbsenceType.VACATION, false))
                .toList());

        Optional<AbsentEmployeeAutoCompletion> result = service.execute(new CompleteTasksForAbsentEmployeeCommand(employeeId, MONTH));

        assertThat(result).isEmpty();
        verifyNoInteractions(monthEndTaskRepository, monthEndClarificationRepository);
    }

    @Test
    void complete_shouldReturnEmptyWithoutZepCall_whenEmployeeIsUnknown() {
        when(userRepository.findById(employeeId)).thenReturn(Optional.empty());

        Optional<AbsentEmployeeAutoCompletion> result = service.execute(new CompleteTasksForAbsentEmployeeCommand(employeeId, MONTH));

        assertThat(result).isEmpty();
        verifyNoInteractions(zepAbsencePort, monthEndTaskRepository, monthEndClarificationRepository);
    }

    @Test
    void complete_shouldReturnEmptyWithoutZepCall_whenEmployeeHasNoZepUsername() {
        User withoutZepUsername = new User(employeeId, null, FullName.of("MEGA", "System"), null, null,
                new EmploymentPeriods(List.of()), Set.of(Role.SYSTEM));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(withoutZepUsername));

        Optional<AbsentEmployeeAutoCompletion> result = service.execute(new CompleteTasksForAbsentEmployeeCommand(employeeId, MONTH));

        assertThat(result).isEmpty();
        verifyNoInteractions(zepAbsencePort, monthEndTaskRepository, monthEndClarificationRepository);
    }

    private void givenEmployeeWithAbsences(List<Absence> absences) {
        User employee = Instancio.of(User.class)
                .set(field(User::id), employeeId)
                .set(field(User::zepUsername), ZEP_USERNAME)
                .create();
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(zepAbsencePort.fetchAbsencesForEmployee(ZEP_USERNAME, MONTH)).thenReturn(new Absences(absences));
    }

    private List<Absence> vacationOnEveryWorkingDay() {
        return workingDays().stream()
                .map(day -> new Absence(day, AbsenceType.VACATION, true))
                .toList();
    }

    private MonthEndTask employeeTask(ProjectId projectId) {
        return MonthEndTask.create(
                MonthEndTaskId.generate(),
                MONTH,
                MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                projectId,
                employeeId,
                Set.of(employeeId)
        );
    }

    private MonthEndTask leadReviewTask(ProjectId projectId, Set<UserId> leadIds) {
        return MonthEndTask.create(
                MonthEndTaskId.generate(),
                MONTH,
                MonthEndTaskType.PROJECT_LEAD_REVIEW,
                projectId,
                employeeId,
                leadIds
        );
    }

    private List<LocalDate> workingDays() {
        return MONTH.atDay(1).datesUntil(MONTH.atEndOfMonth().plusDays(1))
                .filter(OfficeCalendarUtil::isWorkingDay)
                .toList();
    }
}
