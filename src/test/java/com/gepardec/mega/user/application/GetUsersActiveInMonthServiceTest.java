package com.gepardec.mega.user.application;

import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.user.application.port.inbound.GetUsersActiveInMonthQuery;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetUsersActiveInMonthServiceTest {

    @Mock
    UserRepository userRepository;

    GetUsersActiveInMonthService service;

    @BeforeEach
    void setUp() {
        service = new GetUsersActiveInMonthService(userRepository);
    }

    @Test
    void execute_shouldReturnUsersActiveInGivenMonthSortedByName() {
        User zoe = user("Zoe", "Zeller");
        User anna = user("Anna", "Berger");
        when(userRepository.findActiveIn(YearMonth.of(2025, 11))).thenReturn(List.of(zoe, anna));

        List<User> result = service.execute(new GetUsersActiveInMonthQuery(YearMonth.of(2025, 11)));

        assertThat(result).containsExactly(anna, zoe);
    }

    private User user(String firstname, String lastname) {
        return Instancio.of(User.class)
                .set(field(User::name), FullName.of(firstname, lastname))
                .create();
    }
}
