package com.gepardec.mega.notification.domain;

public sealed interface MailNotificationId permits ReminderType, ClarificationNotificationType {

    String name();
}
