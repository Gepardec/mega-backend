# Spec Delta

## REMOVED Requirements

### Requirement: ReminderType implements MailNotificationId
**Reason**: The mail port no longer takes a mail id plus parameters; every mail is a typed value that carries its kind and data. How a reminder identifies its template is an implementation detail of the mail adapter.
**Migration**: Reminders are sent as typed reminder mails through the mail port, as stated by "Notification mails are typed values sent through one port" in `notification-clarification-lifecycle`. Which reminder is sent to whom is unchanged and covered by "Scheduled reminder use case dispatches emails to users by role".
