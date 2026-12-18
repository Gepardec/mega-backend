package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;

public record CompleteTasksForAbsentEmployeeCommand(UserId employeeId, YearMonth month) {

    public CompleteTasksForAbsentEmployeeCommand {
        Objects.requireNonNull(employeeId, "employeeId must not be null");
        Objects.requireNonNull(month, "month must not be null");
    }
}
