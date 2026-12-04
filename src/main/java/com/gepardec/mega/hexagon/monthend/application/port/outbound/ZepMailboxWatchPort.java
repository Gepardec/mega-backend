package com.gepardec.mega.hexagon.monthend.application.port.outbound;

/**
 * Asks the mail provider to push new-mail notifications for the ZEP mailbox to the Pub/Sub webhook.
 * Implementations signal failures with an unchecked exception.
 */
public interface ZepMailboxWatchPort {

    void watch();
}
