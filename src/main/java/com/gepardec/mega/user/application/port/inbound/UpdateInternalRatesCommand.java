package com.gepardec.mega.user.application.port.inbound;

import java.util.List;
import java.util.Objects;

public record UpdateInternalRatesCommand(List<InternalRateUpdate> updates) {

    public UpdateInternalRatesCommand {
        Objects.requireNonNull(updates, "updates must not be null");
    }
}
