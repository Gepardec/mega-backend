package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndStatusOverview;
import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;

public interface GetMonthEndStatusOverviewUseCase {

    MonthEndStatusOverview execute(UserId actorId, YearMonth month, Capacity capacity);
}
