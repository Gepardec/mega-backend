package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.WatchZepMailboxUseCase;
import com.gepardec.mega.monthend.application.port.outbound.ZepMailboxWatchPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
@Transactional(Transactional.TxType.NOT_SUPPORTED)
public class WatchZepMailboxService implements WatchZepMailboxUseCase {

    private final ZepMailboxWatchPort zepMailboxWatchPort;

    @Inject
    public WatchZepMailboxService(ZepMailboxWatchPort zepMailboxWatchPort) {
        this.zepMailboxWatchPort = zepMailboxWatchPort;
    }

    @Override
    public void execute() {
        zepMailboxWatchPort.watch();
    }
}
