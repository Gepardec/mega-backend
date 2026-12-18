package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.monthend.domain.model.MonthEndStatusOverview;

public interface GetMonthEndStatusOverviewUseCase {

    MonthEndStatusOverview execute(GetMonthEndStatusOverviewQuery query);
}
