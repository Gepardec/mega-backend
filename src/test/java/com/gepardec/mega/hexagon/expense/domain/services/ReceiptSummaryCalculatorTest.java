package com.gepardec.mega.hexagon.expense.domain.services;

import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.expense.domain.model.PaymentMethod;
import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReceiptSummaryCalculatorTest {

    @Test
    void calculate_whenReceiptsPaidPrivatelyAndByCompany_thenCountedByPaymentMethod() {
        List<Receipt> receipts = List.of(
                new Receipt(PaymentMethod.PRIVATE, true),
                new Receipt(PaymentMethod.PRIVATE, true),
                new Receipt(PaymentMethod.COMPANY, true));

        ReceiptSummary summary = ReceiptSummaryCalculator.calculate(receipts, CreditCardStatus.HAS_CARD);

        assertThat(summary).isEqualTo(new ReceiptSummary(3, 2, 1, false, CreditCardStatus.HAS_CARD));
    }

    @Test
    void calculate_whenUnrecognisedPaymentMethodMappedToCompany_thenCountsAsCompanyPaid() {
        // the receipt adapter maps every non-private payment method to COMPANY
        ReceiptSummary summary = ReceiptSummaryCalculator.calculate(List.of(new Receipt(PaymentMethod.COMPANY, true)), CreditCardStatus.NO_CARD);

        assertThat(summary.totalReceipts()).isOne();
        assertThat(summary.privateReceipts()).isZero();
        assertThat(summary.companyReceipts()).isOne();
    }

    @Test
    void calculate_whenOneReceiptWithoutAttachment_thenAttachmentsMissing() {
        List<Receipt> receipts = List.of(
                new Receipt(PaymentMethod.PRIVATE, true),
                new Receipt(PaymentMethod.COMPANY, false));

        ReceiptSummary summary = ReceiptSummaryCalculator.calculate(receipts, CreditCardStatus.HAS_CARD);

        assertThat(summary.hasMissingAttachments()).isTrue();
    }

    @Test
    void calculate_whenAllReceiptsHaveAttachments_thenNoAttachmentsMissing() {
        List<Receipt> receipts = List.of(
                new Receipt(PaymentMethod.PRIVATE, true),
                new Receipt(PaymentMethod.COMPANY, true));

        ReceiptSummary summary = ReceiptSummaryCalculator.calculate(receipts, CreditCardStatus.HAS_CARD);

        assertThat(summary.hasMissingAttachments()).isFalse();
    }

    @Test
    void calculate_whenNoReceipts_thenAllZeroAndNoMissingAttachments() {
        ReceiptSummary summary = ReceiptSummaryCalculator.calculate(List.of(), CreditCardStatus.NO_CARD);

        assertThat(summary).isEqualTo(new ReceiptSummary(0, 0, 0, false, CreditCardStatus.NO_CARD));
    }

    @Test
    void calculate_whenCreditCardUnknown_thenCountsReportedAndStatusUnknown() {
        ReceiptSummary summary = ReceiptSummaryCalculator.calculate(List.of(new Receipt(PaymentMethod.PRIVATE, true)), CreditCardStatus.UNKNOWN);

        assertThat(summary).isEqualTo(new ReceiptSummary(1, 1, 0, false, CreditCardStatus.UNKNOWN));
    }
}
