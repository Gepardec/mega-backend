package com.gepardec.mega.hexagon.worktime.application.port.inbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;

import java.time.YearMonth;

public interface GetEmployeeOfficeDaySummaryUseCase {

    OfficeDaySummary execute(UserId employeeId, YearMonth month);
}
