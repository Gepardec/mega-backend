package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.worktime.domain.model.WorkTimeWarning;

import java.time.YearMonth;
import java.util.List;

public interface GetEmployeeWarningsUseCase {
    List<WorkTimeWarning> execute(UserId employeeId, YearMonth month);
}
