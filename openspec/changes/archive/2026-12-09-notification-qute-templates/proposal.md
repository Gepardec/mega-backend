# Proposal

## Why

Notification mails are built by string-replacing `$param$` placeholders in HTML files, with parameters passed as an untyped `Map<String, String>` through the mail port. A wrong or missing parameter goes unnoticed (the clarification-completed template fills its greeting from `$recipient$` and its name from `$firstName$`, the reverse of all other templates), every template repeats greeting and logo, and reminders need a hand-rolled two-pass render. The follow-up change `clarification-kinds` adds richer mail context (project, month, co-recipients, resolution note), which is impractical to add to this mechanism. This change moves mail rendering to Qute type-safe templates first, without changing what recipients receive.

## What Changes

- Mail bodies are rendered from Qute templates that share one base layout (greeting, body, MEGA-Dash hint, logo). The custom placeholder replacement and the reminder two-pass render are removed.
- The notification mail port accepts one typed mail value per mail kind (recipient plus the data that mail needs) instead of a mail id with a free-form parameter map and subject parameter list.
- Template parameters are checked at build time: a template referencing data its mail does not provide fails the build.
- Unused mail templates and subjects are removed: `COMMENT_*`, `ZEP_COMMENT_PROCESSING_ERROR`, `freestyle-template`, and their `mail.*.subject` entries.
- Mails are German only: the unused English mail subjects are removed and the locale parameter disappears from the port (all callers already pass German).
- No change to who receives which mail, nor to subjects and wording.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `notification-clarification-lifecycle`: the requirements on the mail port, mail ids and template rendering are replaced by requirements on typed mails, one template and subject per mail kind, and a shared layout.
- `notification-reminder-scheduling`: the requirement that reminder types are passed to the port as mail ids is removed; reminders are sent as typed reminder mails.

## Impact

- Code: `notification/application/port/outbound/NotificationMailPort`, `notification/domain` (`MailNotificationId`, `ClarificationNotificationType`, `ReminderType`), `ClarificationLifecycleNotificationAdapter`, `SendScheduledRemindersService`, `shared/adapter/outbound/mail/QuarkusMailNotificationAdapter`.
- Resources: `src/main/resources/emails/` is replaced by Qute templates under `src/main/resources/templates/`; `messages.properties` / `messages_en.properties` lose the `mail.*` keys that are no longer used.
- Dependencies: Qute (`quarkus-qute`) is added explicitly if `quarkus-mailer` does not already bring it in.
- Tests: notification adapter and reminder service tests switch to the typed mail values; a new mail adapter test checks rendered subjects and bodies.
- No REST API, database or frontend change.
