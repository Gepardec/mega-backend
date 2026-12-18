package com.gepardec.mega.notification.domain.mail;

public sealed interface ClarificationMail extends NotificationMail
        permits ClarificationCreatedMail, ClarificationDeletedMail, ClarificationCompletedMail {

    ClarificationMailContext context();
}
