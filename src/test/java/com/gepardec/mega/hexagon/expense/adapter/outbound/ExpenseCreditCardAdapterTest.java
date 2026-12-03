package com.gepardec.mega.hexagon.expense.adapter.outbound;

import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseCreditCardAdapterTest {

    private static final Email EMAIL = Email.of("ada@example.com");

    @Mock
    PersonioEmployeePort personioEmployeePort;

    @InjectMocks
    ExpenseCreditCardAdapter adapter;

    @Test
    void creditCardStatus_whenProfileHasCard_thenHasCard() {
        when(personioEmployeePort.findProfileByEmail(EMAIL)).thenReturn(Optional.of(new PersonioProfile(null, null, true)));

        assertThat(adapter.creditCardStatus(EMAIL)).isEqualTo(CreditCardStatus.HAS_CARD);
    }

    @Test
    void creditCardStatus_whenProfileHasNoCard_thenNoCard() {
        when(personioEmployeePort.findProfileByEmail(EMAIL)).thenReturn(Optional.of(new PersonioProfile(null, null, false)));

        assertThat(adapter.creditCardStatus(EMAIL)).isEqualTo(CreditCardStatus.NO_CARD);
    }

    @Test
    void creditCardStatus_whenUnknownToPersonio_thenUnknown() {
        when(personioEmployeePort.findProfileByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThat(adapter.creditCardStatus(EMAIL)).isEqualTo(CreditCardStatus.UNKNOWN);
    }
}
