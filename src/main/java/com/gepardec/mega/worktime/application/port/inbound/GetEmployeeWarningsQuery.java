package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;

public record GetEmployeeWarningsQuery(UserId employeeId, YearMonth month) {

    public GetEmployeeWarningsQuery {
        Objects.requireNonNull(employeeId, "employeeId must not be null");
        Objects.requireNonNull(month, "month must not be null");
    }
}
