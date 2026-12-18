# Design

## Context

- `NotificationMailPort.send(MailNotificationId, Email, String firstName, Locale, Map<String,String>, List<String>)` is called by `ClarificationLifecycleNotificationAdapter` and `SendScheduledRemindersService`. `MailNotificationId` is a sealed interface over `ReminderType` and `ClarificationNotificationType`.
- `QuarkusMailNotificationAdapter` loads `emails/{id}.html`, replaces `$param$` strings, wraps reminders into `reminder-template.html` (two-pass), resolves the subject from `messages[_en].properties` key `mail.{id}.subject` via `MessageFormat`, prefixes it with `mega.mail.subject-prefix`, and attaches `img/logo.png` inline as `<LogoMEGAdash@gepardec.com>`.
- Every caller passes `Locale.GERMAN`; no `emails/<lang>/` directory exists.
- No test covers the mail adapter; `ClarificationLifecycleNotificationAdapterTest` and `SendScheduledRemindersServiceTest` verify port calls with the parameter map.
- Only `shared/adapter/outbound` may use `io.quarkus.mailer` (architecture rule 10). Qute is not restricted, but templates are a presentation detail of the mail adapter.

## Goals / Non-Goals

**Goals:**
- Typed mail values in the port, rendering with Qute type-safe templates and a shared layout, byte-for-byte equivalent wording.
- A mail adapter test that renders each mail kind against the mock mailbox.

**Non-Goals:**
- New mail content or recipient rules (that is `clarification-kinds`).
- Plain-text alternatives, localisation, or moving subjects into templates.

## Decisions

### D1: Port takes a sealed `NotificationMail` domain value

```
notification/domain/mail
  sealed interface NotificationMail permits ReminderMail, ClarificationMail, ZepClarificationProcessingErrorMail
    MailRecipient recipient()
  record MailRecipient(Email email, String firstName)
  record ReminderMail(MailRecipient recipient, ReminderType type)
  sealed interface ClarificationMail extends NotificationMail
    record ClarificationCreatedMail(MailRecipient recipient, String creatorFirstName, String text)
    record ClarificationUpdatedMail(MailRecipient recipient, String creatorFirstName, String text)
    record ClarificationDeletedMail(MailRecipient recipient, String creatorFirstName, String text)
    record ClarificationCompletedMail(MailRecipient recipient, String subjectEmployeeFirstName, String text)
  record ZepClarificationProcessingErrorMail(MailRecipient recipient, String originalRecipient,
                                              String errorMessage, String originalMail)

NotificationMailPort.send(NotificationMail mail)
```

`MailNotificationId` and `ClarificationNotificationType` are deleted; `ReminderType` keeps its scheduling data and loses the `MailNotificationId` interface. Records are domain models (rule 3) and contain only data the mail shows, so `clarification-kinds` can add fields per mail kind without touching other kinds.

Alternative: keep `MailNotificationId` and replace the map with one record per id. Rejected: two parallel hierarchies that must stay in step, which is the problem the sealed type removes.

### D2: Render with `@CheckedTemplate` `TemplateInstance`, send with `Mailer` as today

The adapter declares type-safe templates, e.g.

```
@CheckedTemplate(basePath = "mail", defaultName = CheckedTemplate.HYPHENATED_ELEMENT_NAME)
static class Templates {
    static native TemplateInstance clarificationCreated(ClarificationCreatedMail mail, String megaDashUrl);
    static native TemplateInstance reminder(ReminderMail mail, String megaDashUrl, String wikiEomUrl);
    ...
}
```

and keeps `mailer.send(Mail.withHtml(...).addInlineAttachment(...))` with the rendered string. A `switch` over the sealed `NotificationMail` picks template and subject, so a new mail kind fails compilation until it has both.

Alternative: Quarkus mailer `MailTemplate` / `MailTemplateInstance`. Rejected for now: its `send()` returns a `Uni` that must be awaited in our synchronous observers, and it would move subject prefix and inline logo handling into a second API. Rendering to a string keeps the sending code unchanged.

### D3: Template layout under `src/main/resources/templates/mail/`

```
templates/mail/
  layout.html                 Hallo {recipient.firstName}, {#insert /} <logo>
  reminder.html               {#include mail/layout} "bitte folgende Tätigkeiten vornehmen:"
                              {#switch mail.type} one task list per reminder type {/switch}
                              MEGA-Dash link {/include}
  clarification-created.html  {#include mail/layout} ... {/include}
  clarification-updated.html, clarification-deleted.html, clarification-completed.html
  zep-clarification-processing-error.html
```

Reminder task lists go into the one reminder template (one `{#case}` per type) or into `mail/reminder/<type>.html` included by id; whichever reads better at implementation time, both are checked at build time. `src/main/resources/emails/` is deleted.

### D4: HTML escaping and line breaks

Qute escapes values in `.html` templates by default; the current mechanism inserts them raw. Escaping is decided per value:

| Value | Source | Rendering |
|---|---|---|
| Original ZEP mail in the processing-error mail | HTML body of the ZEP mail | raw (`{mail.originalMail.raw}`), as today |
| Error message in the processing-error mail | exception text | escaped, `\n` → `<br>` |
| Clarification text, names | text field in the frontend, user data | escaped, `\n` → `<br>` for the text |

The template extension `lineBreaks` escapes its input, turns `\n` into `<br>` and returns a `RawString`.

Escaping user-entered text is deliberate: it is plain text, and rendering it raw let any involved party put arbitrary HTML (e.g. a forged link) into another person's mail. The original ZEP mail stays raw because it is HTML generated by ZEP and is shown only to the person who sent it.

Alternative: render every value raw as today. Rejected because of the HTML injection through clarification texts.

### D5: Subjects stay in `messages.properties`, German only

The adapter resolves `mail.<kind>.subject` from the German bundle and formats it with `MessageFormat` as today; the `switch` in D2 supplies the subject argument per kind. `Locale` is removed from the port. The `mail.*` keys in `messages_en.properties` and the `COMMENT_*`, `ZEP_COMMENT_PROCESSING_ERROR` keys in both bundles are removed.

Alternative: subject as a Qute fragment in each template. Rejected for now: no gain while subjects are one-liners, and fragments in an `{#include}` template need extra care not to render into the body.

## Risks / Trade-offs

- [Escaping changes output when text contains `<`, `>` or `&`] → intended; previously such text was injected as HTML. Covered by a test with a `<` in the clarification text.
- [Clarifications created from ZEP mails might store HTML fragments in their text, which would now show as escaped markup] → not checked yet; the mail adapter test in task 3.3 renders a text produced by `ZepMailMessageParser` from a sample ZEP mail, and if it contains markup the parser is fixed to store plain text.
- [Wording drift while rewriting templates] → the mail adapter test asserts subject and key sentences of every mail kind against the current wording.
- [`quarkus-qute` not on the classpath] → task 1.1 checks the dependency tree and adds it explicitly if needed.

## Migration Plan

Pure code and resource change; deploy as usual. Rollback is reverting the commit.
