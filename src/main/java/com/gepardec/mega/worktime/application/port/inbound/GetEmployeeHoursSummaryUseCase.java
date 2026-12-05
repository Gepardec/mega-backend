package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.worktime.domain.model.HoursSummary;

import java.time.YearMonth;

public interface GetEmployeeHoursSummaryUseCase {

    HoursSummary execute(UserId employeeId, YearMonth month);
}
