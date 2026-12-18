package com.gepardec.mega.notification.domain.mail;

public sealed interface NotificationMail permits ReminderMail, ClarificationMail, ZepClarificationProcessingErrorMail {

    MailRecipient recipient();
}
