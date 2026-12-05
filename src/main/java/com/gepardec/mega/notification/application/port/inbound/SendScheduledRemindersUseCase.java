package com.gepardec.mega.notification.application.port.inbound;

import java.time.LocalDate;

public interface SendScheduledRemindersUseCase {

    void execute(LocalDate date);
}
