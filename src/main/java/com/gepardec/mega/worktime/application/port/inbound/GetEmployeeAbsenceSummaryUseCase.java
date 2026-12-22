package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.worktime.domain.model.AbsenceSummary;

public interface GetEmployeeAbsenceSummaryUseCase {

    AbsenceSummary execute(GetEmployeeAbsenceSummaryQuery query);
}
