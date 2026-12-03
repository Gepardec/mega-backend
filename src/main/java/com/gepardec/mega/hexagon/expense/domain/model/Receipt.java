package com.gepardec.mega.hexagon.expense.domain.model;

import java.util.Objects;

/**
 * An expense receipt of an employee, reduced to what the receipt summary needs.
 */
public record Receipt(PaymentMethod paymentMethod, boolean hasAttachment) {

    public Receipt {
        Objects.requireNonNull(paymentMethod, "paymentMethod must not be null");
    }
}
