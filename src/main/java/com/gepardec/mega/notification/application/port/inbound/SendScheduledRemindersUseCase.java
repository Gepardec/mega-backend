package com.gepardec.mega.notification.application.port.inbound;

public interface SendScheduledRemindersUseCase {

    void execute(SendScheduledRemindersCommand command);
}
