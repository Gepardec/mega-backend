package com.gepardec.mega.hexagon.monthend.adapter.inbound;

import com.gepardec.mega.hexagon.monthend.application.port.inbound.WatchZepMailboxUseCase;
import io.quarkus.logging.Log;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.runtime.configuration.ConfigUtils;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

/**
 * Keeps the ZEP mailbox watch active: started at startup in the production profile and renewed daily.
 * A failed watch is logged and never stops startup or the schedule.
 */
@ApplicationScoped
public class ZepMailboxWatchScheduler {

    private final WatchZepMailboxUseCase watchZepMailboxUseCase;

    @Inject
    public ZepMailboxWatchScheduler(WatchZepMailboxUseCase watchZepMailboxUseCase) {
        this.watchZepMailboxUseCase = watchZepMailboxUseCase;
    }

    void onStartup(@Observes StartupEvent event) {
        if (ConfigUtils.isProfileActive("prod")) {
            Log.info("Starting the ZEP mailbox watch. Renewals are handled by the daily schedule.");
            watchSafely();
        }
    }

    @Scheduled(
            identity = "Renew the mailbox watch for the Gmail API every day at 06:00",
            cron = "0 0 6 * * ? *"
    )
    void renewWatch() {
        watchSafely();
    }

    private void watchSafely() {
        try {
            watchZepMailboxUseCase.execute();
        } catch (RuntimeException e) {
            Log.error("Watching the ZEP mailbox failed", e);
        }
    }
}
