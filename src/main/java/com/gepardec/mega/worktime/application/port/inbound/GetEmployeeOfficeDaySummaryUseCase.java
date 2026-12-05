package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.worktime.domain.model.OfficeDaySummary;

import java.time.YearMonth;

public interface GetEmployeeOfficeDaySummaryUseCase {

    OfficeDaySummary execute(UserId employeeId, YearMonth month);
}
