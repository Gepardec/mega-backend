package com.gepardec.mega.hexagon.expense.application.port.outbound;

import com.gepardec.mega.hexagon.expense.domain.model.ExpenseEmployee;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Optional;

public interface ExpenseEmployeeSnapshotPort {

    /**
     * @return the employee when they are active in the month
     */
    Optional<ExpenseEmployee> findActiveById(UserId userId, YearMonth month);
}
