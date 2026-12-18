package com.gepardec.mega.notification.domain.mail;

public sealed interface ClarificationMail extends NotificationMail
        permits ClarificationCreatedMail, ClarificationUpdatedMail, ClarificationDeletedMail, ClarificationCompletedMail {

    String text();
}
