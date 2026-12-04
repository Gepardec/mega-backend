package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gepardec.mega.hexagon.expense.domain.model.PaymentMethod;
import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepPaymentMethodType;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepReceiptRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepReceipt;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepReceiptAttachment;
import io.smallrye.mutiny.Uni;
import org.instancio.Instancio;
import org.instancio.InstancioApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepReceiptAdapterTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final String MONTH_START = "2026-10-01";
    private static final String MONTH_END = "2026-10-31";
    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");

    @Mock
    ZepReceiptRestClient zepReceiptRestClient;

    ZepReceiptAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ZepReceiptAdapter(zepReceiptRestClient);
    }

    @Test
    void fetchReceipts_whenReceiptsOfOtherEmployeesOrMonthsOrUndated_thenDropped() {
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(
                receiptOfAdaInMonth().create(),
                receiptOfAdaInMonth().set(field(ZepReceipt::employeeId), "bob").create(),
                receiptOfAdaInMonth().set(field(ZepReceipt::receiptDate), LocalDate.of(2026, 9, 30)).create(),
                receiptOfAdaInMonth().set(field(ZepReceipt::receiptDate), null).create()));

        List<Receipt> receipts = adapter.fetchReceipts(ZEP_USERNAME, MONTH);

        assertThat(receipts).hasSize(1);
    }

    @Test
    void fetchReceipts_whenNoFilename_thenNoAttachmentWithoutAskingZep() {
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(
                receiptOfAdaInMonth()
                        .set(field(ZepReceipt::paymentMethodType), ZepPaymentMethodType.PRIVATE)
                        .set(field(ZepReceipt::attachmentFileName), "")
                        .create()));

        List<Receipt> receipts = adapter.fetchReceipts(ZEP_USERNAME, MONTH);

        assertThat(receipts).containsExactly(new Receipt(PaymentMethod.PRIVATE, false));
        verify(zepReceiptRestClient, never()).getAttachmentForReceipt(anyInt());
    }

    @Test
    void fetchReceipts_whenAttachmentResponseEmpty_thenNoAttachment() {
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(
                receiptOfAdaInMonth().set(field(ZepReceipt::id), 1).set(field(ZepReceipt::attachmentFileName), "beleg.pdf").create(),
                receiptOfAdaInMonth().set(field(ZepReceipt::id), 2).set(field(ZepReceipt::attachmentFileName), "beleg2.pdf").create()));
        when(zepReceiptRestClient.getAttachmentForReceipt(1)).thenReturn(attachmentResponse(null));
        when(zepReceiptRestClient.getAttachmentForReceipt(2)).thenReturn(attachmentResponse(new ZepReceiptAttachment("")));

        List<Receipt> receipts = adapter.fetchReceipts(ZEP_USERNAME, MONTH);

        assertThat(receipts).extracting(Receipt::hasAttachment).containsExactly(false, false);
    }

    @Test
    void fetchReceipts_whenAttachmentPresent_thenHasAttachment() {
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(
                receiptOfAdaInMonth()
                        .set(field(ZepReceipt::id), 1)
                        .set(field(ZepReceipt::paymentMethodType), ZepPaymentMethodType.COMPANY)
                        .set(field(ZepReceipt::attachmentFileName), "beleg.pdf")
                        .create()));
        when(zepReceiptRestClient.getAttachmentForReceipt(1)).thenReturn(attachmentResponse(new ZepReceiptAttachment("JVBERi0=")));

        List<Receipt> receipts = adapter.fetchReceipts(ZEP_USERNAME, MONTH);

        assertThat(receipts).containsExactly(new Receipt(PaymentMethod.COMPANY, true));
    }

    @Test
    void fetchReceipts_whenPrivatePaymentMethod_thenPrivate() {
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(
                receiptOfAdaInMonth().set(field(ZepReceipt::paymentMethodType), ZepPaymentMethodType.PRIVATE).create()));

        assertThat(adapter.fetchReceipts(ZEP_USERNAME, MONTH)).extracting(Receipt::paymentMethod)
                .containsExactly(PaymentMethod.PRIVATE);
    }

    @Test
    void fetchReceipts_whenCompanyOrMissingPaymentMethod_thenCompany() {
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(
                receiptOfAdaInMonth().set(field(ZepReceipt::paymentMethodType), ZepPaymentMethodType.COMPANY).create(),
                receiptOfAdaInMonth().set(field(ZepReceipt::paymentMethodType), null).create()));

        assertThat(adapter.fetchReceipts(ZEP_USERNAME, MONTH)).extracting(Receipt::paymentMethod)
                .containsExactly(PaymentMethod.COMPANY, PaymentMethod.COMPANY);
    }

    @Test
    void fetchReceipts_whenZepSendsUnknownPaymentMethod_thenCompany() throws Exception {
        ZepReceipt fromZep = new ObjectMapper().registerModule(new JavaTimeModule()).readValue("""
                {"id": 7, "employee_id": "ada", "date": "2026-10-05 00:00:00", "payment_method": "Kreditkarte"}
                """, ZepReceipt.class);
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(fromZep));

        assertThat(adapter.fetchReceipts(ZEP_USERNAME, MONTH)).containsExactly(new Receipt(PaymentMethod.COMPANY, false));
    }

    @Test
    void fetchReceipts_whenAttachmentResponseMissing_thenNoAttachment() {
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(
                receiptOfAdaInMonth().set(field(ZepReceipt::id), 1).set(field(ZepReceipt::attachmentFileName), "beleg.pdf").create()));
        when(zepReceiptRestClient.getAttachmentForReceipt(1)).thenReturn(Uni.createFrom().nullItem());

        assertThat(adapter.fetchReceipts(ZEP_USERNAME, MONTH)).extracting(Receipt::hasAttachment).containsExactly(false);
    }

    @Test
    void fetchReceipts_whenAttachmentRequestFails_thenErrorIsPropagated() {
        RuntimeException failure = new RuntimeException("Something went wrong");
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(lastPage(
                receiptOfAdaInMonth().set(field(ZepReceipt::id), 1).set(field(ZepReceipt::attachmentFileName), "beleg.pdf").create()));
        when(zepReceiptRestClient.getAttachmentForReceipt(1)).thenReturn(Uni.createFrom().failure(failure));

        assertThatThrownBy(() -> adapter.fetchReceipts(ZEP_USERNAME, MONTH)).isSameAs(failure);
    }

    @Test
    void fetchReceipts_whenReceiptListRequestFails_thenErrorIsPropagated() {
        RuntimeException failure = new RuntimeException("Something went wrong");
        when(zepReceiptRestClient.getAllReceiptsForMonth(MONTH_START, MONTH_END, 1)).thenReturn(Uni.createFrom().failure(failure));

        assertThatThrownBy(() -> adapter.fetchReceipts(ZEP_USERNAME, MONTH)).isSameAs(failure);
    }

    private static Uni<ZepResponse<List<ZepReceipt>>> lastPage(ZepReceipt... receipts) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(receipts), new ZepResponse.Links(null, null)));
    }

    private static Uni<ZepResponse<ZepReceiptAttachment>> attachmentResponse(ZepReceiptAttachment attachment) {
        return Uni.createFrom().item(new ZepResponse<>(attachment, null));
    }

    // the adapter only keeps receipts of the requested employee within the requested month,
    // and asks ZEP for an attachment only when a filename is set
    private static InstancioApi<ZepReceipt> receiptOfAdaInMonth() {
        return Instancio.of(ZepReceipt.class)
                .set(field(ZepReceipt::employeeId), ZEP_USERNAME.value())
                .set(field(ZepReceipt::receiptDate), MONTH.atDay(5))
                .set(field(ZepReceipt::attachmentFileName), null);
    }
}
