package com.gepardec.mega.user.application.port.inbound;

import java.util.List;
import java.util.Objects;

public record UpdateReleaseDatesCommand(List<ReleaseDateUpdate> updates) {

    public UpdateReleaseDatesCommand {
        Objects.requireNonNull(updates, "updates must not be null");
    }
}
