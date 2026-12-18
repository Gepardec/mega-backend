package com.gepardec.mega.user.application;

import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.user.application.port.inbound.GetUserReferencesQuery;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetUserReferencesServiceTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 2);

    @Mock
    UserRepository userRepository;

    @InjectMocks
    GetUserReferencesService service;

    @Test
    void getReferences_shouldReturnReferencesOfActiveUsersOnly() {
        User active = user(Set.of(Role.EMPLOYEE), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2025, 1, 1), null)));
        User inactive = user(Set.of(Role.EMPLOYEE), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2024, 1, 1), LocalDate.of(2025, 12, 31))));
        Set<UserId> ids = Set.of(active.id(), inactive.id());
        when(userRepository.findByIds(ids)).thenReturn(List.of(active, inactive));

        List<UserRef> result = service.execute(new GetUserReferencesQuery(ids, MONTH));

        assertThat(result).containsExactly(active.toRef());
    }

    @Test
    void getReferences_shouldIncludeSystemActor() {
        User systemActor = user(Set.of(Role.SYSTEM), new EmploymentPeriods(List.of()));
        when(userRepository.findByIds(Set.of(systemActor.id()))).thenReturn(List.of(systemActor));

        List<UserRef> result = service.execute(new GetUserReferencesQuery(Set.of(systemActor.id()), MONTH));

        assertThat(result).containsExactly(systemActor.toRef());
    }

    @Test
    void getReferences_shouldReturnEmptyWithoutLookup_whenNoIdsGiven() {
        List<UserRef> result = service.execute(new GetUserReferencesQuery(Set.of(), MONTH));

        assertThat(result).isEmpty();
        verifyNoInteractions(userRepository);
    }

    private User user(Set<Role> roles, EmploymentPeriods employmentPeriods) {
        return Instancio.of(User.class)
                .set(field(User::roles), roles)
                .set(field(User::employmentPeriods), employmentPeriods)
                .create();
    }
}
