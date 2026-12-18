package com.gepardec.mega.monthend.application.port.inbound;

import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.UserId;

import java.util.Objects;

public record GetPayrollMonthQuery(UserId actorId, Capacity capacity) {

    public GetPayrollMonthQuery {
        Objects.requireNonNull(actorId, "actorId must not be null");
        Objects.requireNonNull(capacity, "capacity must not be null");
    }
}
