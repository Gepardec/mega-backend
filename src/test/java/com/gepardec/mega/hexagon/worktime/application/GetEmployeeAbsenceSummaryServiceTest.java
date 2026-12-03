package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.FullName;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeBookingZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeExpectedWorkingDaysPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeUserSnapshotPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeVacationBalancePort;
import com.gepardec.mega.hexagon.worktime.domain.error.WorkTimeUserNotFoundException;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectBooking;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetEmployeeAbsenceSummaryServiceTest {

    private static final UserId EMPLOYEE_ID = UserId.of(Instancio.create(UUID.class));
    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");

    @Mock
    WorkTimeUserSnapshotPort userSnapshotPort;

    @Mock
    WorkTimeAbsenceZepPort absencePort;

    @Mock
    WorkTimeExpectedWorkingDaysPort expectedWorkingDaysPort;

    @Mock
    WorkTimeBookingZepPort bookingPort;

    @Mock
    WorkTimeVacationBalancePort vacationBalancePort;

    @InjectMocks
    GetEmployeeAbsenceSummaryService service;

    @Test
    void getAbsenceSummary_whenEmployeeKnown_thenCombinesAllSources() {
        givenActiveEmployee();
        LocalDate monday = LocalDate.of(2026, 10, 12);
        when(absencePort.fetchAbsencesForEmployee(ZEP_USERNAME, MONTH))
                .thenReturn(List.of(new Absence(monday, AbsenceType.VACATION, true)));
        when(expectedWorkingDaysPort.expectedWorkingDays(EMPLOYEE_ID, MONTH)).thenReturn(Set.of(monday));
        when(bookingPort.fetchBookingsForEmployee(ZEP_USERNAME.value(), MONTH)).thenReturn(List.of(doctorVisit()));
        when(vacationBalancePort.availableVacationDays(EMPLOYEE_ID)).thenReturn(Optional.of(new BigDecimal("12.5")));

        AbsenceSummary summary = service.getAbsenceSummary(EMPLOYEE_ID, MONTH);

        assertThat(summary.vacationDays()).isOne();
        assertThat(summary.doctorsVisitTime()).isEqualTo(Duration.ofMinutes(90));
        assertThat(summary.availableVacationDays()).isEqualByComparingTo("12.5");
    }

    @Test
    void getAbsenceSummary_whenVacationBalanceUnknown_thenBalanceNull() {
        givenActiveEmployee();
        when(absencePort.fetchAbsencesForEmployee(ZEP_USERNAME, MONTH)).thenReturn(List.of());
        when(expectedWorkingDaysPort.expectedWorkingDays(EMPLOYEE_ID, MONTH)).thenReturn(Set.of());
        when(bookingPort.fetchBookingsForEmployee(ZEP_USERNAME.value(), MONTH)).thenReturn(List.of());
        when(vacationBalancePort.availableVacationDays(EMPLOYEE_ID)).thenReturn(Optional.empty());

        AbsenceSummary summary = service.getAbsenceSummary(EMPLOYEE_ID, MONTH);

        assertThat(summary.availableVacationDays()).isNull();
        assertThat(summary.doctorsVisitTime()).isZero();
    }

    @Test
    void getAbsenceSummary_whenEmployeeNotActiveInMonth_thenUserNotFound() {
        when(userSnapshotPort.findById(EMPLOYEE_ID, MONTH)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAbsenceSummary(EMPLOYEE_ID, MONTH))
                .isInstanceOf(WorkTimeUserNotFoundException.class);
        verifyNoInteractions(absencePort, expectedWorkingDaysPort, bookingPort, vacationBalancePort);
    }

    private void givenActiveEmployee() {
        when(userSnapshotPort.findById(EMPLOYEE_ID, MONTH))
                .thenReturn(Optional.of(new UserRef(EMPLOYEE_ID, FullName.of("Ada", "Lovelace"), ZEP_USERNAME)));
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
