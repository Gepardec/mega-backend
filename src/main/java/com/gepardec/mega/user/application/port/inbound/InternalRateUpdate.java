package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.domain.model.HourlyRate;

import java.time.LocalDate;
import java.util.Objects;

public record InternalRateUpdate(
        ZepUsername zepUsername,
        HourlyRate hourlyRate,
        LocalDate effectiveFrom
) {

    public InternalRateUpdate {
        Objects.requireNonNull(zepUsername, "zepUsername must not be null");
        Objects.requireNonNull(hourlyRate, "hourlyRate must not be null");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom must not be null");
    }
}
