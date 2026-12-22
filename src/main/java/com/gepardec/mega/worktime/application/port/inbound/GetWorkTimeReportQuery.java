package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;

public record GetWorkTimeReportQuery(UserId actorId, YearMonth month, Capacity capacity) {

    public GetWorkTimeReportQuery {
        Objects.requireNonNull(actorId, "actorId must not be null");
        Objects.requireNonNull(month, "month must not be null");
        Objects.requireNonNull(capacity, "capacity must not be null");
    }
}
