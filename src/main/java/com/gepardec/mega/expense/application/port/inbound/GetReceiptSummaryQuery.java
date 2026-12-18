package com.gepardec.mega.expense.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;

public record GetReceiptSummaryQuery(UserId employeeId, YearMonth month) {

    public GetReceiptSummaryQuery {
        Objects.requireNonNull(employeeId, "employeeId must not be null");
        Objects.requireNonNull(month, "month must not be null");
    }
}
