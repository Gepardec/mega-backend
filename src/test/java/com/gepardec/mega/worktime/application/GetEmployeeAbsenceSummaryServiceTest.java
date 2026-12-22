package com.gepardec.mega.worktime.application;

import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.user.application.port.outbound.ZepRegularWorkingTimesPort;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.PersonioId;
import com.gepardec.mega.user.domain.model.RegularWorkingTimes;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeAbsenceSummaryQuery;
import com.gepardec.mega.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.worktime.domain.model.Absence;
import com.gepardec.mega.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.worktime.domain.model.AbsenceType;
import com.gepardec.mega.worktime.domain.model.Absences;
import com.gepardec.mega.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.worktime.domain.services.ExpectedWorkingTime;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetEmployeeAbsenceSummaryServiceTest {

    private static final RegularWorkingTimes REGULAR_WORKING_TIMES = new RegularWorkingTimes(List.of());

    private static final UserId EMPLOYEE_ID = UserId.of(Instancio.create(UUID.class));
    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");
    private static final PersonioId PERSONIO_ID = PersonioId.of(42);

    @Mock
    UserRepository userRepository;

    @Mock
    ZepAbsencePort absencePort;

    @Mock
    ZepRegularWorkingTimesPort regularWorkingTimesPort;

    @Mock
    ExpectedWorkingTime expectedWorkingTime;

    @Mock
    ZepAttendancePort bookingPort;

    @Mock
    PersonioEmployeePort personioEmployeePort;

    @InjectMocks
    GetEmployeeAbsenceSummaryService service;

    @Test
    void getAbsenceSummary_whenEmployeeKnown_thenCombinesAllSources() {
        givenActiveEmployee(PERSONIO_ID);
        LocalDate monday = LocalDate.of(2026, 10, 12);
        when(absencePort.fetchAbsencesForEmployee(ZEP_USERNAME, MONTH))
                .thenReturn(new Absences(List.of(new Absence(monday, AbsenceType.VACATION, true))));
        when(regularWorkingTimesPort.fetch(ZEP_USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of(monday));
        when(bookingPort.fetchBookings(ZEP_USERNAME, MONTH)).thenReturn(new WorkTimeBookings(List.of(doctorVisit())));
        when(personioEmployeePort.findAvailableVacationDays(PERSONIO_ID)).thenReturn(Optional.of(new BigDecimal("12.5")));

        AbsenceSummary summary = service.execute(new GetEmployeeAbsenceSummaryQuery(EMPLOYEE_ID, MONTH));

        assertThat(summary.vacationDays()).isOne();
        assertThat(summary.doctorsVisitTime()).isEqualTo(Duration.ofMinutes(90));
        assertThat(summary.availableVacationDays()).isEqualByComparingTo("12.5");
    }

    @Test
    void getAbsenceSummary_whenVacationBalanceUnknown_thenBalanceNull() {
        givenActiveEmployee(PERSONIO_ID);
        givenNoAbsencesOrBookings();
        when(personioEmployeePort.findAvailableVacationDays(PERSONIO_ID)).thenReturn(Optional.empty());

        AbsenceSummary summary = service.execute(new GetEmployeeAbsenceSummaryQuery(EMPLOYEE_ID, MONTH));

        assertThat(summary.availableVacationDays()).isNull();
        assertThat(summary.doctorsVisitTime()).isZero();
    }

    @Test
    void getAbsenceSummary_whenEmployeeHasNoPersonioId_thenBalanceNullWithoutPersonioCall() {
        givenActiveEmployee(null);
        givenNoAbsencesOrBookings();

        AbsenceSummary summary = service.execute(new GetEmployeeAbsenceSummaryQuery(EMPLOYEE_ID, MONTH));

        assertThat(summary.availableVacationDays()).isNull();
        verifyNoInteractions(personioEmployeePort);
    }

    @Test
    void getAbsenceSummary_whenEmployeeNotActiveInMonth_thenUserNotFound() {
        User leftBeforeMonth = Instancio.of(User.class)
                .set(field(User::id), EMPLOYEE_ID)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 9, 30))))
                .create();
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(leftBeforeMonth));

        assertThatThrownBy(() -> service.execute(new GetEmployeeAbsenceSummaryQuery(EMPLOYEE_ID, MONTH)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ACTIVE));
        verifyNoInteractions(absencePort, regularWorkingTimesPort, expectedWorkingTime, bookingPort, personioEmployeePort);
    }

    private void givenActiveEmployee(PersonioId personioId) {
        User employee = Instancio.of(User.class)
                .set(field(User::id), EMPLOYEE_ID)
                .set(field(User::zepUsername), ZEP_USERNAME)
                .set(field(User::personioId), personioId)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)))
                .create();
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));
    }

    private void givenNoAbsencesOrBookings() {
        when(absencePort.fetchAbsencesForEmployee(ZEP_USERNAME, MONTH)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(ZEP_USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of());
        when(bookingPort.fetchBookings(ZEP_USERNAME, MONTH)).thenReturn(new WorkTimeBookings(List.of()));
    }

    private static ProjectBooking doctorVisit() {
        LocalDateTime from = LocalDateTime.of(2026, 10, 5, 8, 0);
        return Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::from), from)
                .set(field(ProjectBooking::to), from.plusMinutes(90))
                .set(field(ProjectBooking::process), ProjectBooking.DOCTOR_VISIT_PROCESS)
                .create();
    }
}
