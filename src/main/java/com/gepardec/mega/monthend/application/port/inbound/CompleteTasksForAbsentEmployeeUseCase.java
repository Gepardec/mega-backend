package com.gepardec.mega.monthend.application.port.inbound;

import java.util.Optional;

public interface CompleteTasksForAbsentEmployeeUseCase {

    Optional<AbsentEmployeeAutoCompletion> execute(CompleteTasksForAbsentEmployeeCommand command);
}
