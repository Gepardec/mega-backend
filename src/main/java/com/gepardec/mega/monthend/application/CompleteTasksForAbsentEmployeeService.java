package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.AbsentEmployeeAutoCompletion;
import com.gepardec.mega.monthend.application.port.inbound.CompleteTasksForAbsentEmployeeCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteTasksForAbsentEmployeeUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.monthend.domain.services.FullMonthAbsencePolicy;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.worktime.domain.model.Absences;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
@Transactional
public class CompleteTasksForAbsentEmployeeService implements CompleteTasksForAbsentEmployeeUseCase {

    public static final String SYSTEM_CLARIFICATION_TEXT =
            "Aufgrund von Abwesenheiten wurde der Monat automatisch bestätigt.";

    private final UserRepository userRepository;
    private final ZepAbsencePort zepAbsencePort;
    private final MonthEndTaskRepository monthEndTaskRepository;
    private final MonthEndClarificationRepository monthEndClarificationRepository;
    private final Clock clock;

    @Inject
    public CompleteTasksForAbsentEmployeeService(
            UserRepository userRepository,
            ZepAbsencePort zepAbsencePort,
            MonthEndTaskRepository monthEndTaskRepository,
            MonthEndClarificationRepository monthEndClarificationRepository,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.zepAbsencePort = zepAbsencePort;
        this.monthEndTaskRepository = monthEndTaskRepository;
        this.monthEndClarificationRepository = monthEndClarificationRepository;
        this.clock = clock;
    }

    @Override
    public Optional<AbsentEmployeeAutoCompletion> execute(CompleteTasksForAbsentEmployeeCommand command) {

        Optional<ZepUsername> zepUsername = userRepository.findById(command.employeeId())
                .map(User::zepUsername)
                .filter(username -> !username.value().isBlank());
        if (zepUsername.isEmpty()) {
            return Optional.empty();
        }

        Absences absences = zepAbsencePort.fetchAbsencesForEmployee(zepUsername.get(), command.month());
        if (!FullMonthAbsencePolicy.isAbsentEveryWorkingDay(absences, command.month())) {
            return Optional.empty();
        }

        List<MonthEndTask> openTasks = monthEndTaskRepository.findOpenSubjectTasks(command.employeeId(), command.month());
        if (openTasks.isEmpty()) {
            return Optional.empty();
        }

        List<MonthEndTask> completedTasks = openTasks.stream()
                .map(MonthEndTask::completeBySystem)
                .toList();
        monthEndTaskRepository.saveAll(completedTasks);
        createClarifications(command.month(), command.employeeId(), openTasks);

        return Optional.of(new AbsentEmployeeAutoCompletion(command.employeeId(), command.month()));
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
