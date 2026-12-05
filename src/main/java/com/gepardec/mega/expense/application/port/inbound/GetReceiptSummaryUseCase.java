package com.gepardec.mega.expense.application.port.inbound;

import com.gepardec.mega.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;

public interface GetReceiptSummaryUseCase {

    ReceiptSummary execute(UserId employeeId, YearMonth month);
}
