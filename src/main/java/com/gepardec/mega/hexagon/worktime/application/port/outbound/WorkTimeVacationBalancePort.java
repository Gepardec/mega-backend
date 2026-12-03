package com.gepardec.mega.hexagon.worktime.application.port.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;

import java.math.BigDecimal;
import java.util.Optional;

public interface WorkTimeVacationBalancePort {

    /**
     * @return the currently available paid vacation days of the user, or empty when unknown
     */
    Optional<BigDecimal> availableVacationDays(UserId userId);
}
