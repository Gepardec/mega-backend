package com.gepardec.mega.worktime.application;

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
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeHoursSummaryQuery;
import com.gepardec.mega.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.worktime.domain.model.Absences;
import com.gepardec.mega.worktime.domain.model.HoursSummary;
import com.gepardec.mega.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.worktime.domain.model.WorkTimeBooking;
import com.gepardec.mega.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.worktime.domain.services.ExpectedWorkingTime;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetEmployeeHoursSummaryServiceTest {

    private static final RegularWorkingTimes REGULAR_WORKING_TIMES = new RegularWorkingTimes(List.of());

    private static final UserId EMPLOYEE_ID = UserId.of(Instancio.create(UUID.class));
    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");
    // Wednesday 2026-11-04
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-04T09:00:00Z"), ZoneId.of("Europe/Vienna"));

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

    GetEmployeeHoursSummaryService service;

    @BeforeEach
    void setUp() {
        service = new GetEmployeeHoursSummaryService(userRepository, bookingPort, absencePort, regularWorkingTimesPort, expectedWorkingTime, CLOCK);
    }

    @Test
    void getHoursSummary_whenPastMonth_thenEvaluatesWholeMonth() {
        YearMonth october = YearMonth.of(2026, 10);
        givenMonth(october,
                List.of(booking(LocalDate.of(2026, 10, 30), 8)),
                Map.of(LocalDate.of(2026, 10, 30), Duration.ofHours(8)));

        HoursSummary summary = service.execute(new GetEmployeeHoursSummaryQuery(EMPLOYEE_ID, october));

        assertThat(summary.overtime()).isZero();
    }

    @Test
    void getHoursSummary_whenCurrentMonth_thenEvaluatesUpToToday() {
        YearMonth november = YearMonth.of(2026, 11);
        givenMonth(november,
                List.of(booking(LocalDate.of(2026, 11, 4), 9), booking(LocalDate.of(2026, 11, 5), 8)),
                Map.of(LocalDate.of(2026, 11, 4), Duration.ofHours(8), LocalDate.of(2026, 11, 5), Duration.ofHours(8)));

        HoursSummary summary = service.execute(new GetEmployeeHoursSummaryQuery(EMPLOYEE_ID, november));

        assertThat(summary.overtime()).isEqualTo(Duration.ofHours(1));
        assertThat(summary.totalTime()).isEqualTo(Duration.ofHours(17));
    }

    @Test
    void getHoursSummary_whenFutureMonth_thenZeroOvertime() {
        YearMonth december = YearMonth.of(2026, 12);
        givenMonth(december,
                List.of(booking(LocalDate.of(2026, 12, 1), 8)),
                Map.of(LocalDate.of(2026, 12, 1), Duration.ofHours(8), LocalDate.of(2026, 12, 2), Duration.ofHours(8)));

        HoursSummary summary = service.execute(new GetEmployeeHoursSummaryQuery(EMPLOYEE_ID, december));

        assertThat(summary.overtime()).isZero();
    }

    @Test
    void getHoursSummary_whenNoRegularWorkingTimes_thenOvertimeUnknown() {
        YearMonth october = YearMonth.of(2026, 10);
        givenActiveEmployee(october);
        when(bookingPort.fetchBookings(ZEP_USERNAME, october)).thenReturn(new WorkTimeBookings(List.of()));
        when(absencePort.fetchAbsencesForEmployee(ZEP_USERNAME, october)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(ZEP_USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingHours(any(User.class), eq(REGULAR_WORKING_TIMES), eq(october))).thenReturn(Optional.empty());

        HoursSummary summary = service.execute(new GetEmployeeHoursSummaryQuery(EMPLOYEE_ID, october));

        assertThat(summary.overtime()).isNull();
    }

    @Test
    void getHoursSummary_whenEmployeeNotActiveInMonth_thenUserNotFound() {
        YearMonth october = YearMonth.of(2026, 10);
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee(LocalDate.of(2026, 9, 30))));

        assertThatThrownBy(() -> service.execute(new GetEmployeeHoursSummaryQuery(EMPLOYEE_ID, october)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ACTIVE));
        verifyNoInteractions(bookingPort, absencePort, regularWorkingTimesPort, expectedWorkingTime);
    }

    private void givenMonth(YearMonth month, List<WorkTimeBooking> bookings, Map<LocalDate, Duration> expectedHours) {
        givenActiveEmployee(month);
        when(bookingPort.fetchBookings(ZEP_USERNAME, month)).thenReturn(new WorkTimeBookings(bookings));
        when(absencePort.fetchAbsencesForEmployee(ZEP_USERNAME, month)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(ZEP_USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingHours(any(User.class), eq(REGULAR_WORKING_TIMES), eq(month))).thenReturn(Optional.of(expectedHours));
    }

    private void givenActiveEmployee(YearMonth month) {
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee(null)));
    }

    private static ProjectBooking booking(LocalDate date, long hours) {
        return Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::from), date.atTime(8, 0))
                .set(field(ProjectBooking::to), date.atTime(8, 0).plusHours(hours))
                .create();
    }

    private static User employee(LocalDate employmentEnd) {
        return Instancio.of(User.class)
                .set(field(User::id), EMPLOYEE_ID)
                .set(field(User::zepUsername), ZEP_USERNAME)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), employmentEnd)))
                .create();
    }
}
