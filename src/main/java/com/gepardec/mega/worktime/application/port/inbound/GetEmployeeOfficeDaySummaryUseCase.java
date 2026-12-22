package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.worktime.domain.model.OfficeDaySummary;

public interface GetEmployeeOfficeDaySummaryUseCase {

    OfficeDaySummary execute(GetEmployeeOfficeDaySummaryQuery query);
}
