package com.gepardec.mega.hexagon.expense.application.port.outbound;

import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;

import java.time.YearMonth;
import java.util.List;

public interface ExpenseReceiptZepPort {

    /**
     * @return the receipts of the employee dated in the month, with their attachment state resolved
     */
    List<Receipt> fetchReceipts(ZepUsername zepUsername, YearMonth month);
}
