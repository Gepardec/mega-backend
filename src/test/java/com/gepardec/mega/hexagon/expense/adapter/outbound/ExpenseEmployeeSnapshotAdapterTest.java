package com.gepardec.mega.hexagon.expense.adapter.outbound;

import com.gepardec.mega.hexagon.expense.domain.model.ExpenseEmployee;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.shared.domain.model.FullName;
import com.gepardec.mega.hexagon.shared.domain.model.Role;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseEmployeeSnapshotAdapterTest {

    private static final UserId USER_ID = UserId.generate();

    @Mock
    UserRepository userRepository;

    ExpenseEmployeeSnapshotAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ExpenseEmployeeSnapshotAdapter(userRepository, Mappers.getMapper(ExpenseEmployeeSnapshotMapper.class));
    }

    @Test
    void findActiveById_whenActiveInMonth_thenReturnsSnapshot() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user(LocalDate.of(2020, 1, 1))));

        Optional<ExpenseEmployee> result = adapter.findActiveById(USER_ID, YearMonth.of(2026, 10));

        assertThat(result).hasValue(new ExpenseEmployee(USER_ID, Email.of("ada@example.com"), ZepUsername.of("ada")));
    }

    @Test
    void findActiveById_whenEmploymentStartsLater_thenEmpty() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user(LocalDate.of(2026, 11, 1))));

        assertThat(adapter.findActiveById(USER_ID, YearMonth.of(2026, 10))).isEmpty();
    }

    @Test
    void findActiveById_whenUserUnknown_thenEmpty() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThat(adapter.findActiveById(USER_ID, YearMonth.of(2026, 10))).isEmpty();
    }

    private static User user(LocalDate employmentStart) {
        return new User(
                USER_ID,
                Email.of("ada@example.com"),
                FullName.of("Ada", "Lovelace"),
                ZepUsername.of("ada"),
                null,
                new EmploymentPeriods(new EmploymentPeriod(employmentStart, null)),
                Set.of(Role.EMPLOYEE),
                null
        );
    }
}
