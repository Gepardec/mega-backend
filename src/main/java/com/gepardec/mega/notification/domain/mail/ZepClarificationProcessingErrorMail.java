package com.gepardec.mega.notification.domain.mail;

import java.util.Objects;

public record ZepClarificationProcessingErrorMail(
        MailRecipient recipient,
        String originalRecipient,
        String errorMessage,
        String originalMail
) implements NotificationMail {

    public ZepClarificationProcessingErrorMail {
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(originalRecipient, "originalRecipient must not be null");
        Objects.requireNonNull(errorMessage, "errorMessage must not be null");
        Objects.requireNonNull(originalMail, "originalMail must not be null");
    }
}
