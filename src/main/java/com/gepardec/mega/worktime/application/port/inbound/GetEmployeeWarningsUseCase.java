package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.worktime.domain.model.WorkTimeWarning;

import java.util.List;

public interface GetEmployeeWarningsUseCase {
    List<WorkTimeWarning> execute(GetEmployeeWarningsQuery query);
}
