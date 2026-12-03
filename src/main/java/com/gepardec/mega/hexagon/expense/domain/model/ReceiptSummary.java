package com.gepardec.mega.hexagon.expense.domain.model;

import java.util.Objects;

/**
 * Receipts of an employee in a payroll month, split by payment method.
 */
public record ReceiptSummary(
        int totalReceipts,
        int privateReceipts,
        int companyReceipts,
        boolean hasMissingAttachments,
        CreditCardStatus creditCardStatus
) {

    public ReceiptSummary {
        Objects.requireNonNull(creditCardStatus, "creditCardStatus must not be null");
    }
}
