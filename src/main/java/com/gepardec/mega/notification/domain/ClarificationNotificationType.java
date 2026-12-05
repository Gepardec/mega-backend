package com.gepardec.mega.notification.domain;

public enum ClarificationNotificationType implements MailNotificationId {
    CLARIFICATION_CREATED,
    CLARIFICATION_UPDATED,
    CLARIFICATION_COMPLETED,
    CLARIFICATION_DELETED,
    ZEP_CLARIFICATION_PROCESSING_ERROR
}
