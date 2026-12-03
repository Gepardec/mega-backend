package com.gepardec.mega.hexagon.worktime.application.port.inbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.worktime.domain.model.HoursSummary;

import java.time.YearMonth;

public interface GetEmployeeHoursSummaryUseCase {

    HoursSummary getHoursSummary(UserId employeeId, YearMonth month);
}
