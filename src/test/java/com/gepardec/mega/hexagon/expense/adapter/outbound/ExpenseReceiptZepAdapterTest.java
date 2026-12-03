package com.gepardec.mega.hexagon.expense.adapter.outbound;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gepardec.mega.hexagon.expense.domain.model.PaymentMethod;
import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.zep.rest.dto.ZepReceipt;
import com.gepardec.mega.zep.rest.dto.ZepReceiptAttachment;
import com.gepardec.mega.zep.rest.service.ReceiptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseReceiptZepAdapterTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");

    @Mock
    ReceiptService receiptService;

    ExpenseReceiptZepAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ExpenseReceiptZepAdapter(receiptService);
    }

    @Test
    void fetchReceipts_whenReceiptsOfOtherEmployeesOrMonthsOrUndated_thenDropped() {
        when(receiptService.getAllReceiptsInRange(MONTH)).thenReturn(List.of(
                receipt(1, "ada", LocalDate.of(2026, 10, 5), "privat", null),
                receipt(2, "bob", LocalDate.of(2026, 10, 5), "privat", null),
                receipt(3, "ada", LocalDate.of(2026, 9, 30), "privat", null),
                receipt(4, "ada", null, "privat", null)));

        List<Receipt> receipts = adapter.fetchReceipts(ZEP_USERNAME, MONTH);

        assertThat(receipts).hasSize(1);
    }

    @Test
    void fetchReceipts_whenNoFilename_thenNoAttachmentWithoutAskingZep() {
        when(receiptService.getAllReceiptsInRange(MONTH)).thenReturn(List.of(
                receipt(1, "ada", LocalDate.of(2026, 10, 5), "privat", "")));

        List<Receipt> receipts = adapter.fetchReceipts(ZEP_USERNAME, MONTH);

        assertThat(receipts).containsExactly(new Receipt(PaymentMethod.PRIVATE, false));
        verify(receiptService, never()).getAttachmentByReceiptId(anyInt(), any());
    }

    @Test
    void fetchReceipts_whenAttachmentResponseEmpty_thenNoAttachment() {
        when(receiptService.getAllReceiptsInRange(MONTH)).thenReturn(List.of(
                receipt(1, "ada", LocalDate.of(2026, 10, 5), "privat", "beleg.pdf"),
                receipt(2, "ada", LocalDate.of(2026, 10, 6), "privat", "beleg2.pdf")));
        when(receiptService.getAttachmentByReceiptId(1, "beleg.pdf")).thenReturn(Optional.empty());
        when(receiptService.getAttachmentByReceiptId(2, "beleg2.pdf")).thenReturn(Optional.of(new ZepReceiptAttachment("")));

        List<Receipt> receipts = adapter.fetchReceipts(ZEP_USERNAME, MONTH);

        assertThat(receipts).extracting(Receipt::hasAttachment).containsExactly(false, false);
    }

    @Test
    void fetchReceipts_whenAttachmentPresent_thenHasAttachment() {
        when(receiptService.getAllReceiptsInRange(MONTH)).thenReturn(List.of(
                receipt(1, "ada", LocalDate.of(2026, 10, 5), "Firma", "beleg.pdf")));
        when(receiptService.getAttachmentByReceiptId(1, "beleg.pdf")).thenReturn(Optional.of(new ZepReceiptAttachment("JVBERi0=")));

        List<Receipt> receipts = adapter.fetchReceipts(ZEP_USERNAME, MONTH);

        assertThat(receipts).containsExactly(new Receipt(PaymentMethod.COMPANY, true));
    }

    @Test
    void fetchReceipts_whenPrivatePaymentMethod_thenPrivate() {
        when(receiptService.getAllReceiptsInRange(MONTH)).thenReturn(List.of(
                receipt(1, "ada", LocalDate.of(2026, 10, 5), "privat", null)));

        assertThat(adapter.fetchReceipts(ZEP_USERNAME, MONTH)).extracting(Receipt::paymentMethod)
                .containsExactly(PaymentMethod.PRIVATE);
    }

    @Test
    void fetchReceipts_whenCompanyOrMissingPaymentMethod_thenCompany() {
        when(receiptService.getAllReceiptsInRange(MONTH)).thenReturn(List.of(
                receipt(1, "ada", LocalDate.of(2026, 10, 5), "Firma", null),
                receipt(2, "ada", LocalDate.of(2026, 10, 5), null, null)));

        assertThat(adapter.fetchReceipts(ZEP_USERNAME, MONTH)).extracting(Receipt::paymentMethod)
                .containsExactly(PaymentMethod.COMPANY, PaymentMethod.COMPANY);
    }

    @Test
    void fetchReceipts_whenZepSendsUnknownPaymentMethod_thenCompany() throws Exception {
        ZepReceipt fromZep = new ObjectMapper().registerModule(new JavaTimeModule()).readValue("""
                {"id": 7, "employee_id": "ada", "date": "2026-10-05 00:00:00", "payment_method": "Kreditkarte"}
                """, ZepReceipt.class);
        when(receiptService.getAllReceiptsInRange(MONTH)).thenReturn(List.of(fromZep));

        assertThat(adapter.fetchReceipts(ZEP_USERNAME, MONTH)).containsExactly(new Receipt(PaymentMethod.COMPANY, false));
    }

    private static ZepReceipt receipt(int id, String employee, LocalDate date, String paymentMethod, String filename) {
        return ZepReceipt.builder()
                .id(id)
                .employeeId(employee)
                .receiptDate(date)
                .paymentMethodType(paymentMethod)
                .attachmentFileName(filename)
                .build();
    }
}
