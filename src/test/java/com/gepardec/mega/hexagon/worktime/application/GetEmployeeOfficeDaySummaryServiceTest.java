package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.FullName;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeExpectedWorkingDaysPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeUserSnapshotPort;
import com.gepardec.mega.hexagon.worktime.domain.error.WorkTimeUserNotFoundException;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetEmployeeOfficeDaySummaryServiceTest {

    private static final UserId EMPLOYEE_ID = UserId.of(Instancio.create(UUID.class));
    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");

    @Mock
    WorkTimeUserSnapshotPort userSnapshotPort;

    @Mock
    WorkTimeAbsenceZepPort absencePort;

    @Mock
    WorkTimeExpectedWorkingDaysPort expectedWorkingDaysPort;

    @InjectMocks
    GetEmployeeOfficeDaySummaryService service;

    @Test
    void getOfficeDaySummary_whenEmployeeKnown_thenCombinesAbsencesAndExpectedDays() {
        LocalDate thursday = LocalDate.of(2026, 10, 1);
        LocalDate friday = LocalDate.of(2026, 10, 2);
        when(userSnapshotPort.findById(EMPLOYEE_ID, MONTH))
                .thenReturn(Optional.of(new UserRef(EMPLOYEE_ID, FullName.of("Ada", "Lovelace"), ZEP_USERNAME)));
        when(absencePort.fetchAbsencesForEmployee(ZEP_USERNAME, MONTH))
                .thenReturn(List.of(new Absence(thursday, AbsenceType.HOME_OFFICE, true)));
        when(expectedWorkingDaysPort.expectedWorkingDays(EMPLOYEE_ID, MONTH)).thenReturn(Set.of(thursday, friday));

        OfficeDaySummary summary = service.getOfficeDaySummary(EMPLOYEE_ID, MONTH);

        assertThat(summary).isEqualTo(new OfficeDaySummary(1, 1, 1));
    }

    @Test
    void getOfficeDaySummary_whenEmployeeNotActiveInMonth_thenUserNotFound() {
        when(userSnapshotPort.findById(EMPLOYEE_ID, MONTH)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getOfficeDaySummary(EMPLOYEE_ID, MONTH))
                .isInstanceOf(WorkTimeUserNotFoundException.class);
        verifyNoInteractions(absencePort, expectedWorkingDaysPort);
    }
}
