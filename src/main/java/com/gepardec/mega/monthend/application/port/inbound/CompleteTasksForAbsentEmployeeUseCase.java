package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Optional;

public interface CompleteTasksForAbsentEmployeeUseCase {

    Optional<AbsentEmployeeAutoCompletion> execute(UserId employeeId, YearMonth month);
}
