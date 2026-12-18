package com.gepardec.mega.notification.domain.mail;

import java.util.Objects;

public record ClarificationDeletedMail(MailRecipient recipient, String creatorFirstName, String text) implements ClarificationMail {

    public ClarificationDeletedMail {
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(creatorFirstName, "creatorFirstName must not be null");
        Objects.requireNonNull(text, "text must not be null");
    }
}
