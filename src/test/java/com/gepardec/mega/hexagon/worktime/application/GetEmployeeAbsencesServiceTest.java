package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.domain.error.WorkTimeUserNotFoundException;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetEmployeeAbsencesServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkTimeAbsenceZepPort workTimeAbsenceZepPort;

    private GetEmployeeAbsencesService service;

    @BeforeEach
    void setUp() {
        service = new GetEmployeeAbsencesService(userRepository, workTimeAbsenceZepPort);
    }

    @Test
    void getAbsences_shouldReturnAbsencesForKnownEmployee() {
        UserId employeeId = UserId.of(Instancio.create(UUID.class));
        YearMonth month = YearMonth.of(2026, 3);
        ZepUsername zepUsername = ZepUsername.of("ada");
        List<Absence> absences = List.of(new Absence(LocalDate.of(2026, 3, 2), AbsenceType.VACATION, true));
        when(userRepository.findById(employeeId)).thenReturn(Optional.of(activeEmployee(employeeId, zepUsername)));
        when(workTimeAbsenceZepPort.fetchAbsencesForEmployee(zepUsername, month)).thenReturn(absences);

        List<Absence> result = service.getAbsences(employeeId, month);

        assertThat(result).containsExactlyElementsOf(absences);
    }

    @Test
    void getAbsences_shouldThrowWhenEmployeeIsUnknown() {
        UserId employeeId = UserId.of(Instancio.create(UUID.class));
        YearMonth month = YearMonth.of(2026, 3);
        when(userRepository.findById(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAbsences(employeeId, month))
                .isInstanceOf(WorkTimeUserNotFoundException.class)
                .hasMessage("user not found: " + employeeId.value());
    }

    private static User activeEmployee(UserId id, ZepUsername zepUsername) {
        return Instancio.of(User.class)
                .set(field(User::id), id)
                .set(field(User::zepUsername), zepUsername)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)))
                .create();
    }
}
