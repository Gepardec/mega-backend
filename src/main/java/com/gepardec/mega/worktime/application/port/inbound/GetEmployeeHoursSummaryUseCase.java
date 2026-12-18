package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.worktime.domain.model.HoursSummary;

public interface GetEmployeeHoursSummaryUseCase {

    HoursSummary execute(GetEmployeeHoursSummaryQuery query);
}
