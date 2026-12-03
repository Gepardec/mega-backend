package com.gepardec.mega.hexagon.monthend.application;

import com.gepardec.mega.hexagon.monthend.application.port.inbound.AbsentEmployeeAutoCompletion;
import com.gepardec.mega.hexagon.monthend.application.port.inbound.CompleteTasksForAbsentEmployeeUseCase;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.hexagon.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.hexagon.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.hexagon.monthend.domain.services.FullMonthAbsencePolicy;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
@Transactional
public class CompleteTasksForAbsentEmployeeService implements CompleteTasksForAbsentEmployeeUseCase {

    public static final String SYSTEM_CLARIFICATION_TEXT =
            "Aufgrund von Abwesenheiten wurde der Monat automatisch bestätigt.";

    private final UserRepository userRepository;
    private final WorkTimeAbsenceZepPort workTimeAbsenceZepPort;
    private final MonthEndTaskRepository monthEndTaskRepository;
    private final MonthEndClarificationRepository monthEndClarificationRepository;
    private final Clock clock;

    @Inject
    public CompleteTasksForAbsentEmployeeService(
            UserRepository userRepository,
            WorkTimeAbsenceZepPort workTimeAbsenceZepPort,
            MonthEndTaskRepository monthEndTaskRepository,
            MonthEndClarificationRepository monthEndClarificationRepository,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.workTimeAbsenceZepPort = workTimeAbsenceZepPort;
        this.monthEndTaskRepository = monthEndTaskRepository;
        this.monthEndClarificationRepository = monthEndClarificationRepository;
        this.clock = clock;
    }

    @Override
    public Optional<AbsentEmployeeAutoCompletion> complete(UserId employeeId, YearMonth month) {
        Objects.requireNonNull(employeeId, "employeeId must not be null");
        Objects.requireNonNull(month, "month must not be null");

        Optional<ZepUsername> zepUsername = userRepository.findById(employeeId)
                .map(User::zepUsername)
                .filter(username -> !username.value().isBlank());
        if (zepUsername.isEmpty()) {
            return Optional.empty();
        }

        List<Absence> absences = workTimeAbsenceZepPort.fetchAbsencesForEmployee(zepUsername.get(), month);
        if (!FullMonthAbsencePolicy.isAbsentEveryWorkingDay(absences, month)) {
            return Optional.empty();
        }

        List<MonthEndTask> openTasks = monthEndTaskRepository.findOpenSubjectTasks(employeeId, month);
        if (openTasks.isEmpty()) {
            return Optional.empty();
        }

        List<MonthEndTask> completedTasks = openTasks.stream()
                .map(MonthEndTask::completeBySystem)
                .toList();
        monthEndTaskRepository.saveAll(completedTasks);
        createClarifications(month, employeeId, openTasks);

        return Optional.of(new AbsentEmployeeAutoCompletion(employeeId, month));
    }

    private void createClarifications(YearMonth month, UserId employeeId, List<MonthEndTask> openTasks) {
        openTasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                .forEach(leadTask -> monthEndClarificationRepository.save(
                        MonthEndClarification.createBySystem(
                                MonthEndClarificationId.generate(),
                                month,
                                leadTask.projectId(),
                                employeeId,
                                leadTask.eligibleActorIds(),
                                SYSTEM_CLARIFICATION_TEXT,
                                clock.instant()
                        )
                ));
    }
}
