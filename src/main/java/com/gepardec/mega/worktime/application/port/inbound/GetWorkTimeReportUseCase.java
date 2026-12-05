package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.worktime.domain.model.WorkTimeReport;

import java.time.YearMonth;

public interface GetWorkTimeReportUseCase {

    WorkTimeReport execute(UserId actorId, YearMonth month, Capacity capacity);
}
