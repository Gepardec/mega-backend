package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;

public interface GetPayrollMonthUseCase {

    YearMonth execute(UserId actorId, Capacity capacity);
}
