package com.gepardec.mega.hexagon.expense.domain.model;

import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;

import java.util.Objects;
import java.util.Optional;

/**
 * Whether an employee holds a company credit card, as far as it is known.
 */
public enum CreditCardStatus {
    HAS_CARD,
    NO_CARD,
    UNKNOWN;

    /**
     * @param profile the employee's Personio profile, empty when Personio does not know the employee
     */
    public static CreditCardStatus of(Optional<PersonioProfile> profile) {
        Objects.requireNonNull(profile, "profile must not be null");

        return profile
                .map(found -> found.hasCompanyCreditCard() ? HAS_CARD : NO_CARD)
                .orElse(UNKNOWN);
    }
}
