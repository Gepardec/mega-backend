package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;

public record AbsentEmployeeAutoCompletion(UserId employeeId, YearMonth month) {
}
