package com.gepardec.mega.monthend.application.port.inbound;

import java.time.YearMonth;

public interface GetPayrollMonthUseCase {

    YearMonth execute(GetPayrollMonthQuery query);
}
