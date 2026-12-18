package com.gepardec.mega.expense.application.port.inbound;

import com.gepardec.mega.expense.domain.model.ReceiptSummary;

public interface GetReceiptSummaryUseCase {

    ReceiptSummary execute(GetReceiptSummaryQuery query);
}
