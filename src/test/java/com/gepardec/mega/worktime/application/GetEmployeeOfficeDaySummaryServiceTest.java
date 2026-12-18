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
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeOfficeDaySummaryQuery;
import com.gepardec.mega.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.worktime.domain.model.Absence;
import com.gepardec.mega.worktime.domain.model.AbsenceType;
import com.gepardec.mega.worktime.domain.model.Absences;
import com.gepardec.mega.worktime.domain.model.OfficeDaySummary;
import com.gepardec.mega.worktime.domain.services.ExpectedWorkingTime;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetEmployeeOfficeDaySummaryServiceTest {

    private static final RegularWorkingTimes REGULAR_WORKING_TIMES = new RegularWorkingTimes(List.of());

    private static final UserId EMPLOYEE_ID = UserId.of(Instancio.create(UUID.class));
    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");

    @Mock
    UserRepository userRepository;

    @Mock
    ZepAbsencePort absencePort;

    @Mock
    ZepRegularWorkingTimesPort regularWorkingTimesPort;

    @Mock
    ExpectedWorkingTime expectedWorkingTime;

    @InjectMocks
    GetEmployeeOfficeDaySummaryService service;

    @Test
    void getOfficeDaySummary_whenEmployeeKnown_thenCombinesAbsencesAndExpectedDays() {
        LocalDate thursday = LocalDate.of(2026, 10, 1);
        LocalDate friday = LocalDate.of(2026, 10, 2);
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee(null)));
        when(absencePort.fetchAbsencesForEmployee(ZEP_USERNAME, MONTH))
                .thenReturn(new Absences(List.of(new Absence(thursday, AbsenceType.HOME_OFFICE, true))));
        when(regularWorkingTimesPort.fetch(ZEP_USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of(thursday, friday));

        OfficeDaySummary summary = service.execute(new GetEmployeeOfficeDaySummaryQuery(EMPLOYEE_ID, MONTH));

        assertThat(summary).isEqualTo(new OfficeDaySummary(1, 1, 1));
    }

    @Test
    void getOfficeDaySummary_whenEmployeeNotActiveInMonth_thenUserNotFound() {
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee(LocalDate.of(2026, 9, 30))));

        assertThatThrownBy(() -> service.execute(new GetEmployeeOfficeDaySummaryQuery(EMPLOYEE_ID, MONTH)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ACTIVE));
        verifyNoInteractions(absencePort, regularWorkingTimesPort, expectedWorkingTime);
    }

    private static User employee(LocalDate employmentEnd) {
        return Instancio.of(User.class)
                .set(field(User::id), EMPLOYEE_ID)
                .set(field(User::zepUsername), ZEP_USERNAME)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), employmentEnd)))
                .create();
    }
}
