package com.gepardec.mega.worktime.application;

import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.outbound.ZepRegularWorkingTimesPort;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.RegularWorkingTimes;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeWarningsQuery;
import com.gepardec.mega.worktime.application.port.outbound.WarningRuleSettingsPort;
import com.gepardec.mega.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.worktime.application.port.outbound.ZepMealEntryPort;
import com.gepardec.mega.worktime.application.port.outbound.ZepProjectTaskPort;
import com.gepardec.mega.worktime.domain.model.Absence;
import com.gepardec.mega.worktime.domain.model.AbsenceType;
import com.gepardec.mega.worktime.domain.model.Absences;
import com.gepardec.mega.worktime.domain.model.JourneyBooking;
import com.gepardec.mega.worktime.domain.model.JourneyDirection;
import com.gepardec.mega.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.worktime.domain.model.ProjectTask;
import com.gepardec.mega.worktime.domain.model.Task;
import com.gepardec.mega.worktime.domain.model.TravelAllowanceTasks;
import com.gepardec.mega.worktime.domain.model.Vehicle;
import com.gepardec.mega.worktime.domain.model.WarningRule;
import com.gepardec.mega.worktime.domain.model.WarningRuleSetting;
import com.gepardec.mega.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.worktime.domain.model.WorkTimeWarning;
import com.gepardec.mega.worktime.domain.model.WorkTimeWarningType;
import com.gepardec.mega.worktime.domain.model.WorkingLocation;
import com.gepardec.mega.worktime.domain.services.ExpectedWorkingTime;
import com.gepardec.mega.worktime.domain.services.warning.WorkTimeWarningEvaluator;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetEmployeeWarningsServiceTest {

    private static final RegularWorkingTimes REGULAR_WORKING_TIMES = new RegularWorkingTimes(List.of());
    private static final YearMonth MONTH = YearMonth.of(2026, 5);
    private static final UserId USER_ID = UserId.of(Instancio.create(UUID.class));
    private static final ZepUsername USERNAME = ZepUsername.of("ada");

    @Mock
    UserRepository userRepository;
    @Mock
    ZepAttendancePort bookingPort;
    @Mock
    ZepAbsencePort absencePort;
    @Mock
    ZepRegularWorkingTimesPort regularWorkingTimesPort;
    @Mock
    ExpectedWorkingTime expectedWorkingTime;
    @Mock
    ProjectRepository projectRepository;
    @Mock
    ZepMealEntryPort mealEntryPort;
    @Mock
    ZepProjectTaskPort projectTaskPort;
    @Mock
    WarningRuleSettingsPort ruleSettingsPort;
    private GetEmployeeWarningsService service;

    @BeforeEach
    void setUp() {
        lenient().when(ruleSettingsPort.findAll()).thenReturn(settings(Set.of()));
        service = new GetEmployeeWarningsService(userRepository, bookingPort, absencePort, regularWorkingTimesPort, expectedWorkingTime,
                projectRepository, mealEntryPort, projectTaskPort, ruleSettingsPort, new WorkTimeWarningEvaluator(), Clock.fixed(Instant.parse("2026-05-10T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void getWarnings_homeOfficeAbsenceDoesNotExcuseMissingEntry() {
        var missing = MONTH.atDay(4);
        var booked = MONTH.atDay(5);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of(bookingOn(booked))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, MONTH)).thenReturn(new Absences(List.of(
                new Absence(missing, AbsenceType.HOME_OFFICE, true))));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of(missing, booked));

        assertThat(service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH)))
                .contains(new WorkTimeWarning(missing, WorkTimeWarningType.NO_TIME_ENTRY, null));
    }

    @Test
    void getWarnings_nonHomeOfficeAbsenceExcusesMissingEntry() {
        var excused = MONTH.atDay(4);
        var booked = MONTH.atDay(5);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of(bookingOn(booked))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, MONTH)).thenReturn(new Absences(List.of(
                new Absence(excused, AbsenceType.VACATION, true))));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of(excused, booked));

        assertThat(service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH))).extracting(WorkTimeWarning::type)
                .doesNotContain(WorkTimeWarningType.NO_TIME_ENTRY);
    }

    @Test
    void getWarnings_excludesCurrentAndLaterDaysUsingInjectedClock() {
        var missing = MONTH.atDay(4);
        var booked = MONTH.atDay(5);
        var today = MONTH.atDay(10);
        var future = MONTH.atDay(11);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of(bookingOn(booked))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, MONTH)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of(missing, booked, today, future));

        assertThat(service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH)))
                .filteredOn(warning -> warning.type() == WorkTimeWarningType.NO_TIME_ENTRY)
                .extracting(WorkTimeWarning::date)
                .containsExactly(missing);
    }

    @Test
    void getWarnings_unknownEmployeeThrowsNotFound() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH))).isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ACTIVE));
    }

    @Test
    void getWarnings_emptyMonthShortCircuitsExternalAbsenceAndExpectedDayFetches() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of()));
        assertThat(service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH))).singleElement()
                .extracting("type").isEqualTo(WorkTimeWarningType.EMPTY_ENTRY_LIST);
    }

    @Test
    void getWarnings_emptyMonthDoesNotQueryProjectBillability() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of()));

        service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH));

        verify(projectRepository, never()).findByZepId(anyInt());
    }

    @Test
    void getWarnings_passesBillableProjectIdsOfBookedProjectsToEvaluator() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), october)).thenReturn(new WorkTimeBookings(List.of(
                nonBillableBookingOn(date, 42), nonBillableBookingOn(date, 42), nonBillableBookingOn(date, null))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, october)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(october))).thenReturn(Set.of(date));
        when(projectRepository.findByZepId(42)).thenReturn(Optional.of(billableProject(42)));

        service.execute(new GetEmployeeWarningsQuery(USER_ID, october));

        verify(projectRepository).findByZepId(42);
    }

    @Test
    void getWarnings_bookingOnUnknownProjectDoesNotFailTheRequest() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), october)).thenReturn(new WorkTimeBookings(List.of(nonBillableBookingOn(date, 99))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, october)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(october))).thenReturn(Set.of(date));
        when(projectRepository.findByZepId(99)).thenReturn(Optional.empty());

        assertThat(service.execute(new GetEmployeeWarningsQuery(USER_ID, october))).isNotNull();
    }

    @Test
    void getWarnings_tripDayWithoutMealEntryYieldsMealEntryMissing() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        stubMonthWithDayTrip(october, date);
        when(mealEntryPort.fetchMealEntryDates(USERNAME, october)).thenReturn(Set.of());

        assertThat(serviceAt("2026-10-10T00:00:00Z").execute(new GetEmployeeWarningsQuery(USER_ID, october)))
                .contains(new WorkTimeWarning(date, WorkTimeWarningType.MEAL_ENTRY_MISSING, null));
    }

    @Test
    void getWarnings_tripDayWithMealEntryYieldsNoMealEntryMissing() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        stubMonthWithDayTrip(october, date);
        when(mealEntryPort.fetchMealEntryDates(USERNAME, october)).thenReturn(Set.of(date));

        assertThat(serviceAt("2026-10-10T00:00:00Z").execute(new GetEmployeeWarningsQuery(USER_ID, october))).extracting(WorkTimeWarning::type)
                .doesNotContain(WorkTimeWarningType.MEAL_ENTRY_MISSING);
    }

    @Test
    void getWarnings_monthWithoutJourneysDoesNotQueryMealEntries() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of(bookingOn(MONTH.atDay(5)))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, MONTH)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of());

        service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH));

        verify(mealEntryPort, never()).fetchMealEntryDates(any(), any());
    }

    @Test
    void getWarnings_disabledMealEntryRuleProducesNoWarningsAndSkipsMealEntryFetch() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        stubMonthWithDayTrip(october, date);
        when(ruleSettingsPort.findAll()).thenReturn(settings(Set.of(), WarningRule.MEAL_ENTRY));

        assertThat(serviceAt("2026-10-10T00:00:00Z").execute(new GetEmployeeWarningsQuery(USER_ID, october))).extracting(WorkTimeWarning::type)
                .doesNotContain(WorkTimeWarningType.MEAL_ENTRY_MISSING);
        verify(mealEntryPort, never()).fetchMealEntryDates(any(), any());
    }

    @Test
    void getWarnings_rulesNeedingBillabilityDisabled_skipsBillableProjectLookup() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of(nonBillableBookingOn(MONTH.atDay(5), 42))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, MONTH)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of());
        when(ruleSettingsPort.findAll()).thenReturn(settings(Set.of(),
                WarningRule.INTERNAL_NOTE, WarningRule.TRAVEL_ALLOWANCE));

        service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH));

        verify(projectRepository, never()).findByZepId(anyInt());
    }

    @Test
    void getWarnings_onlyTravelAllowanceActive_doesNotLoadBillableProjectIds() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), october)).thenReturn(new WorkTimeBookings(List.of(nonBillableBookingOn(date, 42))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, october)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(october))).thenReturn(Set.of());
        when(ruleSettingsPort.findAll()).thenReturn(settings(Set.of(), WarningRule.INTERNAL_NOTE));

        service.execute(new GetEmployeeWarningsQuery(USER_ID, october));

        verify(projectRepository, never()).findByZepId(anyInt());
        verify(projectTaskPort).fetchTasks(TravelAllowanceTasks.candidatesIn(Set.of(42)));
    }

    @Test
    void getWarnings_passesDistinctProjectIdsOfAllBookingsToTaskLookup() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), october)).thenReturn(new WorkTimeBookings(List.of(
                nonBillableBookingOn(date, 42), nonBillableBookingOn(date, 42), nonBillableBookingOn(date, 7),
                nonBillableBookingOn(date, null), journeyOn(date.atTime(8, 0), JourneyDirection.TO, 9))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, october)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(october))).thenReturn(Set.of());
        lenient().when(projectRepository.findByZepId(anyInt())).thenReturn(Optional.empty());

        service.execute(new GetEmployeeWarningsQuery(USER_ID, october));

        verify(projectTaskPort).fetchTasks(TravelAllowanceTasks.candidatesIn(Set.of(42, 7, 9)));
    }

    @Test
    void getWarnings_travelAllowanceRuleDisabled_doesNotLookUpTasks() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), october)).thenReturn(new WorkTimeBookings(List.of(nonBillableBookingOn(date, 42))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, october)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(october))).thenReturn(Set.of());
        lenient().when(projectRepository.findByZepId(anyInt())).thenReturn(Optional.empty());
        when(ruleSettingsPort.findAll()).thenReturn(settings(Set.of(), WarningRule.TRAVEL_ALLOWANCE));

        service.execute(new GetEmployeeWarningsQuery(USER_ID, october));

        verify(projectTaskPort, never()).fetchTasks(any());
    }

    @Test
    void getWarnings_travelAllowanceOnInternForTripOnProjectWithOwnTask_yieldsWrongProject() {
        YearMonth october = YearMonth.of(2026, 10);
        var date = october.atDay(6);
        var journey = Instancio.of(JourneyBooking.class)
                .set(field(JourneyBooking::from), date.atTime(6, 0))
                .set(field(JourneyBooking::to), date.atTime(7, 0))
                .set(field(JourneyBooking::direction), JourneyDirection.TO)
                .set(field(JourneyBooking::vehicle), Vehicle.CAR_INACTIVE)
                .set(field(JourneyBooking::start), "Wien")
                .set(field(JourneyBooking::destination), "Linz")
                .set(field(JourneyBooking::projectZepId), 42)
                .create();
        var allowance = Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::from), date.atTime(8, 0))
                .set(field(ProjectBooking::to), date.atTime(8, 30))
                .set(field(ProjectBooking::task), Task.BEARBEITEN)
                .set(field(ProjectBooking::workingLocation), WorkingLocation.MAIN)
                .set(field(ProjectBooking::process), "873")
                .set(field(ProjectBooking::projectZepId), 3)
                .create();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), october)).thenReturn(new WorkTimeBookings(List.of(journey, allowance)));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, october)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(october))).thenReturn(Set.of());
        lenient().when(projectRepository.findByZepId(anyInt())).thenReturn(Optional.empty());
        when(mealEntryPort.fetchMealEntryDates(USERNAME, october)).thenReturn(Set.of());
        when(projectTaskPort.fetchTasks(TravelAllowanceTasks.candidatesIn(Set.of(42, 3)))).thenReturn(List.of(new ProjectTask(42, 2000, "Reisepauschale")));

        assertThat(serviceAt("2026-10-10T00:00:00Z").execute(new GetEmployeeWarningsQuery(USER_ID, october)))
                .contains(new WorkTimeWarning(date, WorkTimeWarningType.TRAVEL_ALLOWANCE_WRONG_PROJECT, null));
    }

    @Test
    void getWarnings_emptyMonthDoesNotLoadRuleSettings() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of()));

        service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH));

        verify(ruleSettingsPort, never()).findAll();
    }

    @Test
    void getWarnings_missingSettingTreatsRuleAsDisabledAndKeepsOtherWarnings() {
        var missing = MONTH.atDay(4);
        var booked = MONTH.atDay(5);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of(bookingOn(booked))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, MONTH)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of(missing, booked));
        when(ruleSettingsPort.findAll()).thenReturn(settings(Set.of(WarningRule.MEAL_ENTRY)));

        assertThat(service.execute(new GetEmployeeWarningsQuery(USER_ID, MONTH)))
                .contains(new WorkTimeWarning(missing, WorkTimeWarningType.NO_TIME_ENTRY, null));
    }

    private static List<WarningRuleSetting> settings(Set<WarningRule> withoutSetting, WarningRule... disabled) {
        Set<WarningRule> disabledRules = Set.of(disabled);
        Set<WarningRule> dated = Set.of(WarningRule.INTERNAL_NOTE,
                WarningRule.MEAL_ENTRY, WarningRule.TRAVEL_ALLOWANCE);
        return Arrays.stream(WarningRule.values())
                .filter(rule -> !withoutSetting.contains(rule))
                .map(rule -> new WarningRuleSetting(rule, !disabledRules.contains(rule),
                        dated.contains(rule) ? LocalDate.of(2026, 10, 1) : null))
                .toList();
    }

    private GetEmployeeWarningsService serviceAt(String instant) {
        return new GetEmployeeWarningsService(userRepository, bookingPort, absencePort, regularWorkingTimesPort, expectedWorkingTime,
                projectRepository, mealEntryPort, projectTaskPort, ruleSettingsPort, new WorkTimeWarningEvaluator(), Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    private void stubMonthWithDayTrip(YearMonth month, LocalDate date) {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), month)).thenReturn(new WorkTimeBookings(List.of(
                journeyOn(date.atTime(8, 0), JourneyDirection.TO), journeyOn(date.atTime(16, 0), JourneyDirection.BACK))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, month)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(month))).thenReturn(Set.of(date));
        lenient().when(projectRepository.findByZepId(anyInt())).thenReturn(Optional.empty());
    }

    private JourneyBooking journeyOn(LocalDateTime from, JourneyDirection direction, Integer projectZepId) {
        return Instancio.of(JourneyBooking.class)
                .set(field(JourneyBooking::from), from)
                .set(field(JourneyBooking::to), from.plusHours(1))
                .set(field(JourneyBooking::direction), direction)
                .set(field(JourneyBooking::projectZepId), projectZepId)
                .create();
    }

    private JourneyBooking journeyOn(LocalDateTime from, JourneyDirection direction) {
        return Instancio.of(JourneyBooking.class)
                .set(field(JourneyBooking::from), from)
                .set(field(JourneyBooking::to), from.plusHours(1))
                .set(field(JourneyBooking::direction), direction)
                .create();
    }

    private ProjectBooking nonBillableBookingOn(LocalDate date, Integer projectZepId) {
        return Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::from), date.atTime(8, 0))
                .set(field(ProjectBooking::to), date.atTime(9, 0))
                .set(field(ProjectBooking::task), Task.BEARBEITEN)
                .set(field(ProjectBooking::workingLocation), WorkingLocation.MAIN)
                .set(field(ProjectBooking::billable), false)
                .set(field(ProjectBooking::note), "Intern - Test")
                .set(field(ProjectBooking::projectZepId), projectZepId)
                .create();
    }

    private ProjectBooking bookingOn(LocalDate date) {
        return Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::from), date.atTime(8, 0))
                .set(field(ProjectBooking::to), date.atTime(9, 0))
                .set(field(ProjectBooking::task), Task.BEARBEITEN)
                .set(field(ProjectBooking::workingLocation), WorkingLocation.MAIN)
                .set(field(ProjectBooking::billable), true)
                .set(field(ProjectBooking::note), "Test")
                .create();
    }

    private User user() {
        return Instancio.of(User.class)
                .set(field(User::id), USER_ID)
                .set(field(User::zepUsername), USERNAME)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)))
                .create();
    }

    private Project billableProject(int zepId) {
        return Instancio.of(Project.class)
                .set(field(Project::zepId), zepId)
                .set(field(Project::billable), true)
                .create();
    }
}
