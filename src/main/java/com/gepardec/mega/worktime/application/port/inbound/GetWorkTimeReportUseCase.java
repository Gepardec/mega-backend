package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.worktime.domain.model.WorkTimeReport;

public interface GetWorkTimeReportUseCase {

    WorkTimeReport execute(GetWorkTimeReportQuery query);
}
