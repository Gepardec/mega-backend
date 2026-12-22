package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;
import java.util.Set;

public record GetUserReferencesQuery(Set<UserId> userIds, YearMonth month) {

    public GetUserReferencesQuery {
        Objects.requireNonNull(userIds, "userIds must not be null");
        Objects.requireNonNull(month, "month must not be null");
    }
}
