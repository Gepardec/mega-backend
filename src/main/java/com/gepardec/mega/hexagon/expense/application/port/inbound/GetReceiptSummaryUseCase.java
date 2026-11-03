package com.gepardec.mega.hexagon.expense.application.port.inbound;

import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;

import java.time.YearMonth;

public interface GetReceiptSummaryUseCase {

    ReceiptSummary getReceiptSummary(UserId employeeId, YearMonth month);
}
