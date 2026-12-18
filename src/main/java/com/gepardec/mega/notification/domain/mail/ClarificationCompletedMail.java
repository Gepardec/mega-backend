package com.gepardec.mega.notification.domain.mail;

import java.util.Objects;

/**
 * @param resolutionNote {@code null} when the clarification was resolved without a note
 */
public record ClarificationCompletedMail(
        MailRecipient recipient,
        ClarificationMailContext context,
        String resolverName,
        String resolutionNote
) implements ClarificationMail {

    public ClarificationCompletedMail {
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(context, "context must not be null");
        Objects.requireNonNull(resolverName, "resolverName must not be null");
    }
}
