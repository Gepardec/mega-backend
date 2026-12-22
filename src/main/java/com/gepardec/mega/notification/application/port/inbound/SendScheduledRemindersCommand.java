package com.gepardec.mega.notification.application.port.inbound;

import java.time.LocalDate;
import java.util.Objects;

public record SendScheduledRemindersCommand(LocalDate date) {

    public SendScheduledRemindersCommand {
        Objects.requireNonNull(date, "date must not be null");
    }
}
