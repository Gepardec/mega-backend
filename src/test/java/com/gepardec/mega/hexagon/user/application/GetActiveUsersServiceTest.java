package com.gepardec.mega.hexagon.user.application;

import com.gepardec.mega.hexagon.shared.domain.model.FullName;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetActiveUsersServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-10T10:00:00Z"), ZoneId.of("Europe/Vienna"));

    @Mock
    UserRepository userRepository;

    GetActiveUsersService service;

    @BeforeEach
    void setUp() {
        service = new GetActiveUsersService(userRepository, CLOCK);
    }

    @Test
    void getActiveUsers_shouldUsePreviousPayrollMonth_whenNoMonthGiven() {
        User user = user("Anna", "Berger");
        when(userRepository.findActiveIn(YearMonth.of(2026, 2))).thenReturn(List.of(user));

        List<User> result = service.getActiveUsers();

        assertThat(result).containsExactly(user);
    }

    @Test
    void getActiveUsers_shouldReturnUsersActiveInGivenMonthSortedByName() {
        User zoe = user("Zoe", "Zeller");
        User anna = user("Anna", "Berger");
        when(userRepository.findActiveIn(YearMonth.of(2025, 11))).thenReturn(List.of(zoe, anna));

        List<User> result = service.getActiveUsers(YearMonth.of(2025, 11));

        assertThat(result).containsExactly(anna, zoe);
    }

    private User user(String firstname, String lastname) {
        return Instancio.of(User.class)
                .set(field(User::name), FullName.of(firstname, lastname))
                .create();
    }
}
