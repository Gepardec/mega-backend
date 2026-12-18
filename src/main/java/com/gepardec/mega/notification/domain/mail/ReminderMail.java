package com.gepardec.mega.notification.domain.mail;

import com.gepardec.mega.notification.domain.ReminderType;

import java.util.Objects;

public record ReminderMail(MailRecipient recipient, ReminderType type) implements NotificationMail {

    public ReminderMail {
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(type, "type must not be null");
    }
}
