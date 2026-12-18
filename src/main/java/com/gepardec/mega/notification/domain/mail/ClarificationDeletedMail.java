package com.gepardec.mega.notification.domain.mail;

import java.util.List;
import java.util.Objects;

/**
 * @param coRecipientNames the other people who get the same mail
 */
public record ClarificationDeletedMail(MailRecipient recipient, ClarificationMailContext context, List<String> coRecipientNames)
        implements ClarificationMail {

    public ClarificationDeletedMail {
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(context, "context must not be null");
        coRecipientNames = List.copyOf(coRecipientNames);
    }
}
