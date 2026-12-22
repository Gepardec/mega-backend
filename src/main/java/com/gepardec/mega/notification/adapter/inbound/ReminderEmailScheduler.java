package com.gepardec.mega.notification.adapter.inbound;

import com.gepardec.mega.notification.application.port.inbound.SendScheduledRemindersCommand;
import com.gepardec.mega.notification.application.port.inbound.SendScheduledRemindersUseCase;
import io.quarkus.logging.Log;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;

@ApplicationScoped
public class ReminderEmailScheduler {

    private final SendScheduledRemindersUseCase sendScheduledRemindersUseCase;

    @Inject
    public ReminderEmailScheduler(SendScheduledRemindersUseCase sendScheduledRemindersUseCase) {
        this.sendScheduledRemindersUseCase = sendScheduledRemindersUseCase;
    }

    @Scheduled(
            identity = "Send E-Mail reminder to users",
            cron = "0 0 7 ? * MON-FRI"
    )
    void sendReminder() {
        LocalDate today = LocalDate.now();
        Log.infof("Starting scheduled reminder dispatch for %s", today);
        sendScheduledRemindersUseCase.execute(new SendScheduledRemindersCommand(today));
        Log.infof("Finished scheduled reminder dispatch for %s", today);
    }
}
