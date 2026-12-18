package com.gepardec.mega.notification.domain.mail;

import java.util.Objects;

public record ClarificationCompletedMail(MailRecipient recipient, String subjectEmployeeFirstName, String text)
        implements ClarificationMail {

    public ClarificationCompletedMail {
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(subjectEmployeeFirstName, "subjectEmployeeFirstName must not be null");
        Objects.requireNonNull(text, "text must not be null");
    }
}
