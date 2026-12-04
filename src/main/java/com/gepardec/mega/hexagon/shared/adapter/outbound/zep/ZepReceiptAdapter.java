package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.expense.application.port.outbound.ZepReceiptPort;
import com.gepardec.mega.hexagon.expense.domain.model.PaymentMethod;
import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepReceiptRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepReceiptAttachment;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepPaymentMethodType;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepReceipt;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
public class ZepReceiptAdapter implements ZepReceiptPort {

    private final ZepReceiptRestClient zepReceiptRestClient;

    @Inject
    public ZepReceiptAdapter(@RestClient ZepReceiptRestClient zepReceiptRestClient) {
        this.zepReceiptRestClient = zepReceiptRestClient;
    }

    @Override
    public List<Receipt> fetchReceipts(ZepUsername zepUsername, YearMonth month) {
        Objects.requireNonNull(zepUsername, "zepUsername must not be null");
        Objects.requireNonNull(month, "month must not be null");

        Log.infof("Loading ZEP receipts for %s", month);
        String startDate = month.atDay(1).toString();
        String endDate = month.atEndOfMonth().toString();
        return ZepPaging.fetchAll(page -> zepReceiptRestClient.getAllReceiptsForMonth(startDate, endDate, page), "receipts")
                .await().indefinitely()
                .stream()
                .filter(receipt -> zepUsername.value().equals(receipt.employeeId()))
                .filter(receipt -> receipt.receiptDate() != null && YearMonth.from(receipt.receiptDate()).equals(month))
                .map(this::toReceipt)
                .toList();
    }

    private Receipt toReceipt(ZepReceipt receipt) {
        return new Receipt(toPaymentMethod(receipt.paymentMethodType()), hasAttachment(receipt));
    }

    private static PaymentMethod toPaymentMethod(ZepPaymentMethodType paymentMethodType) {
        return paymentMethodType == ZepPaymentMethodType.PRIVATE ? PaymentMethod.PRIVATE : PaymentMethod.COMPANY;
    }

    private boolean hasAttachment(ZepReceipt receipt) {
        if (StringUtils.isEmpty(receipt.attachmentFileName()) || receipt.id() == null) {
            return false;
        }
        return fetchAttachment(receipt.id())
                .filter(attachment -> StringUtils.isNotEmpty(attachment.fileContent()))
                .isPresent();
    }

    private Optional<ZepReceiptAttachment> fetchAttachment(int receiptId) {
        return zepReceiptRestClient.getAttachmentForReceipt(receiptId)
                .onFailure().invoke(ex -> Log.warn("Error retrieving attachments for receipt", ex))
                .map(response -> Optional.ofNullable(response).map(ZepResponse::data))
                .await().indefinitely();
    }
}
