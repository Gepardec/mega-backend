package com.gepardec.mega.hexagon.expense.domain.model;

import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CreditCardStatusTest {

    @Test
    void of_whenProfileHasCard_thenHasCard() {
        assertThat(CreditCardStatus.of(Optional.of(new PersonioProfile(null, null, true))))
                .isEqualTo(CreditCardStatus.HAS_CARD);
    }

    @Test
    void of_whenProfileHasNoCard_thenNoCard() {
        assertThat(CreditCardStatus.of(Optional.of(new PersonioProfile(null, null, false))))
                .isEqualTo(CreditCardStatus.NO_CARD);
    }

    @Test
    void of_whenUnknownToPersonio_thenUnknown() {
        assertThat(CreditCardStatus.of(Optional.empty())).isEqualTo(CreditCardStatus.UNKNOWN);
    }
}
