package com.gepardec.mega.hexagon.worktime.application.port.inbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceSummary;

import java.time.YearMonth;

public interface GetEmployeeAbsenceSummaryUseCase {

    AbsenceSummary getAbsenceSummary(UserId employeeId, YearMonth month);
}
