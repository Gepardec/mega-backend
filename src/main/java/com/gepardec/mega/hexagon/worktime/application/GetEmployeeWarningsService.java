package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.project.domain.model.Project;
import com.gepardec.mega.hexagon.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeWarningsUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WarningRuleSettingsPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeBookingZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeMealEntryZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeProjectTaskZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeRegularWorkingTimesZepPort;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.TravelAllowanceTasks;
import com.gepardec.mega.hexagon.worktime.domain.model.WarningRule;
import com.gepardec.mega.hexagon.worktime.domain.model.WarningRuleSettings;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeEvaluation;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeWarning;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeWarnings;
import com.gepardec.mega.hexagon.worktime.domain.services.ExpectedWorkingTime;
import com.gepardec.mega.hexagon.worktime.domain.services.warning.WorkTimeWarningEvaluator;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
@Transactional
public class GetEmployeeWarningsService implements GetEmployeeWarningsUseCase {
    private final UserRepository userRepository;
    private final WorkTimeBookingZepPort bookingPort;
    private final WorkTimeAbsenceZepPort absencePort;
    private final WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort;
    private final ExpectedWorkingTime expectedWorkingTime;
    private final ProjectRepository projectRepository;
    private final WorkTimeMealEntryZepPort mealEntryPort;
    private final WorkTimeProjectTaskZepPort projectTaskPort;
    private final WarningRuleSettingsPort ruleSettingsPort;
    private final WorkTimeWarningEvaluator warningEvaluator;
    private final Clock clock;

    @Inject
    public GetEmployeeWarningsService(UserRepository userRepository, WorkTimeBookingZepPort bookingPort,
                                      WorkTimeAbsenceZepPort absencePort, WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort,
                                      ExpectedWorkingTime expectedWorkingTime,
                                      ProjectRepository projectRepository, WorkTimeMealEntryZepPort mealEntryPort,
                                      WorkTimeProjectTaskZepPort projectTaskPort,
                                      WarningRuleSettingsPort ruleSettingsPort, Clock clock) {
        this(userRepository, bookingPort, absencePort, regularWorkingTimesPort, expectedWorkingTime, projectRepository, mealEntryPort,
                projectTaskPort, ruleSettingsPort, new WorkTimeWarningEvaluator(), clock);
    }

    GetEmployeeWarningsService(UserRepository userRepository, WorkTimeBookingZepPort bookingPort,
                               WorkTimeAbsenceZepPort absencePort, WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort,
                               ExpectedWorkingTime expectedWorkingTime,
                               ProjectRepository projectRepository, WorkTimeMealEntryZepPort mealEntryPort,
                               WorkTimeProjectTaskZepPort projectTaskPort,
                               WarningRuleSettingsPort ruleSettingsPort, WorkTimeWarningEvaluator warningEvaluator, Clock clock) {
        this.userRepository = userRepository;
        this.bookingPort = bookingPort;
        this.absencePort = absencePort;
        this.regularWorkingTimesPort = regularWorkingTimesPort;
        this.expectedWorkingTime = expectedWorkingTime;
        this.projectRepository = projectRepository;
        this.mealEntryPort = mealEntryPort;
        this.projectTaskPort = projectTaskPort;
        this.ruleSettingsPort = ruleSettingsPort;
        this.warningEvaluator = warningEvaluator;
        this.clock = clock;
    }

    @Override
    public List<WorkTimeWarning> getWarnings(UserId employeeId, YearMonth month) {
        User employee = ActiveEmployeeResolver.resolve(userRepository, employeeId, month);

        WorkTimeBookings bookings = new WorkTimeBookings(
                bookingPort.fetchBookingsForEmployee(employee.zepUsername().value(), month)
        );
        LocalDate today = LocalDate.now(clock);
        if (bookings.isEmpty()) {
            return WorkTimeWarnings.noEntries().values();
        }
        WarningRuleSettings settings = loadRuleSettings();
        Set<LocalDate> excusedDates = absencePort.fetchAbsencesForEmployee(employee.zepUsername(), month).stream()
                .filter(absence -> absence.type() != AbsenceType.HOME_OFFICE)
                .map(Absence::date)
                .collect(Collectors.toUnmodifiableSet());
        return warningEvaluator.evaluate(new WorkTimeEvaluation(
                bookings,
                month,
                today,
                expectedWorkingTime.expectedWorkingDays(employee, regularWorkingTimesPort.fetch(employee.zepUsername()), month),
                excusedDates,
                billableProjectZepIds(bookings, settings),
                mealEntryDates(employee, bookings, month, settings),
                travelAllowanceTasks(bookings, settings)), settings).values();
    }

    private WarningRuleSettings loadRuleSettings() {
        WarningRuleSettings settings = new WarningRuleSettings(ruleSettingsPort.findAll());
        if (!settings.missingRules().isEmpty()) {
            Log.warnf("Warning rules without setting, treated as disabled: %s", settings.missingRules());
        }
        return settings;
    }

    private Set<LocalDate> mealEntryDates(User employee, WorkTimeBookings bookings, YearMonth month,
                                          WarningRuleSettings settings) {
        if (!settings.isActive(WarningRule.MEAL_ENTRY) || bookings.journeys().isEmpty()) {
            return Set.of();
        }
        return mealEntryPort.fetchMealEntryDates(employee.zepUsername(), month);
    }

    private Set<Integer> billableProjectZepIds(WorkTimeBookings bookings, WarningRuleSettings settings) {
        if (!settings.isActive(WarningRule.INTERNAL_NOTE)) {
            return Set.of();
        }
        return bookedProjectZepIds(bookings).stream()
                .filter(zepId -> projectRepository.findByZepId(zepId)
                        .map(Project::billable)
                        .orElse(false))
                .collect(Collectors.toUnmodifiableSet());
    }

    private TravelAllowanceTasks travelAllowanceTasks(WorkTimeBookings bookings, WarningRuleSettings settings) {
        if (!settings.isActive(WarningRule.TRAVEL_ALLOWANCE)) {
            return TravelAllowanceTasks.none();
        }
        Set<Integer> bookedProjectZepIds = bookedProjectZepIds(bookings);
        if (bookedProjectZepIds.isEmpty()) {
            return TravelAllowanceTasks.none();
        }
        return TravelAllowanceTasks.from(projectTaskPort.fetchTasks(bookedProjectZepIds));
    }

    private static Set<Integer> bookedProjectZepIds(WorkTimeBookings bookings) {
        return bookings.values().stream()
                .map(WorkTimeBooking::projectZepId)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }
}
