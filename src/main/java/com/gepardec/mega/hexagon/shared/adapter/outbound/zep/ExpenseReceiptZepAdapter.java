package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseReceiptZepPort;
import com.gepardec.mega.hexagon.expense.domain.model.PaymentMethod;
import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.zep.rest.dto.ZepPaymentMethodType;
import com.gepardec.mega.zep.rest.dto.ZepReceipt;
import com.gepardec.mega.zep.rest.service.ReceiptService;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.apache.commons.lang3.StringUtils;

import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

@ApplicationScoped
public class ExpenseReceiptZepAdapter implements ExpenseReceiptZepPort {

    private final ReceiptService receiptService;

    @Inject
    public ExpenseReceiptZepAdapter(ReceiptService receiptService) {
        this.receiptService = receiptService;
    }

    @Override
    public List<Receipt> fetchReceipts(ZepUsername zepUsername, YearMonth month) {
        Objects.requireNonNull(zepUsername, "zepUsername must not be null");
        Objects.requireNonNull(month, "month must not be null");

        Log.infof("Loading ZEP receipts for %s", month);
        return receiptService.getAllReceiptsInRange(month).stream()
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
        return receiptService.getAttachmentByReceiptId(receipt.id(), receipt.attachmentFileName())
                .filter(attachment -> StringUtils.isNotEmpty(attachment.fileContent()))
                .isPresent();
    }
}
