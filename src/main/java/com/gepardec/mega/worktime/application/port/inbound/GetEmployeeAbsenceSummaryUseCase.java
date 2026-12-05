package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.worktime.domain.model.AbsenceSummary;

import java.time.YearMonth;

public interface GetEmployeeAbsenceSummaryUseCase {

    AbsenceSummary execute(UserId employeeId, YearMonth month);
}
