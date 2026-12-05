package com.gepardec.mega.expense.application.port.outbound;

import com.gepardec.mega.expense.domain.model.Receipt;
import com.gepardec.mega.shared.domain.model.ZepUsername;

import java.time.YearMonth;
import java.util.List;

public interface ZepReceiptPort {

    /**
     * @return the receipts of the employee dated in the month, with their attachment state resolved
     */
    List<Receipt> fetchReceipts(ZepUsername zepUsername, YearMonth month);
}
