package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.time.LocalDate;
import java.util.Objects;

public record ReleaseDateUpdate(UserId userId, LocalDate releaseDate) {

    public ReleaseDateUpdate {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(releaseDate, "releaseDate must not be null");
    }
}
