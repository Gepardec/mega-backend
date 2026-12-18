package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.util.Objects;

public record GetUserQuery(UserId userId) {

    public GetUserQuery {
        Objects.requireNonNull(userId, "userId must not be null");
    }
}
