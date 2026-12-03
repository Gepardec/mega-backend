package com.gepardec.mega.hexagon.expense.domain.services;

import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.expense.domain.model.PaymentMethod;
import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;

import java.util.Collection;
import java.util.Objects;

/**
 * Counts receipts by payment method and flags missing attachments.
 */
public final class ReceiptSummaryCalculator {

    private ReceiptSummaryCalculator() {
    }

    public static ReceiptSummary calculate(Collection<Receipt> receipts, CreditCardStatus creditCardStatus) {
        Objects.requireNonNull(receipts, "receipts must not be null");

        int privateReceipts = (int) receipts.stream()
                .filter(receipt -> receipt.paymentMethod() == PaymentMethod.PRIVATE)
                .count();
        boolean hasMissingAttachments = receipts.stream().anyMatch(receipt -> !receipt.hasAttachment());

        return new ReceiptSummary(
                receipts.size(),
                privateReceipts,
                receipts.size() - privateReceipts,
                hasMissingAttachments,
                creditCardStatus
        );
    }
}
