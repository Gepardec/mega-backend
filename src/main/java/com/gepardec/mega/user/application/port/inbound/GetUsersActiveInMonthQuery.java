package com.gepardec.mega.user.application.port.inbound;

import java.time.YearMonth;
import java.util.Objects;

public record GetUsersActiveInMonthQuery(YearMonth payrollMonth) {

    public GetUsersActiveInMonthQuery {
        Objects.requireNonNull(payrollMonth, "payrollMonth must not be null");
    }
}
