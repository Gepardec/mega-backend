package com.gepardec.mega.hexagon.worktime.adapter.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.PersonioId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkTimeVacationBalanceAdapterTest {

    @Mock
    UserRepository userRepository;

    @Mock
    PersonioEmployeePort personioEmployeePort;

    @InjectMocks
    WorkTimeVacationBalanceAdapter adapter;

    private final UserId userId = UserId.of(Instancio.create(UUID.class));

    @Test
    void availableVacationDays_whenUserHasPersonioId_thenReturnsBalanceFromPersonio() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user(PersonioId.of(42))));
        when(personioEmployeePort.findAvailableVacationDays(PersonioId.of(42))).thenReturn(Optional.of(new BigDecimal("12.5")));

        assertThat(adapter.availableVacationDays(userId)).hasValue(new BigDecimal("12.5"));
    }

    @Test
    void availableVacationDays_whenUserHasNoPersonioId_thenEmptyWithoutPersonioCall() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user(null)));

        assertThat(adapter.availableVacationDays(userId)).isEmpty();
        verifyNoInteractions(personioEmployeePort);
    }

    @Test
    void availableVacationDays_whenPersonioHasNoBalance_thenEmpty() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user(PersonioId.of(42))));
        when(personioEmployeePort.findAvailableVacationDays(PersonioId.of(42))).thenReturn(Optional.empty());

        assertThat(adapter.availableVacationDays(userId)).isEmpty();
    }

    @Test
    void availableVacationDays_whenUserUnknown_thenEmpty() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThat(adapter.availableVacationDays(userId)).isEmpty();
        verifyNoInteractions(personioEmployeePort);
    }

    private User user(PersonioId personioId) {
        return Instancio.of(User.class)
                .set(field(User::id), userId)
                .set(field(User::personioId), personioId)
                .create();
    }
}
