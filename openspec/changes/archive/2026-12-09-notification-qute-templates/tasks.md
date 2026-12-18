# Tasks

## 1. Setup

- [x] 1.1 Check with `mvn dependency:tree -Dincludes=io.quarkus:quarkus-qute` whether Qute comes in through `quarkus-mailer`; add `quarkus-qute` to `pom.xml` if not, and verify `mvn compile` succeeds

## 2. Typed mails in the notification domain and port

- [x] 2.1 Add `MailRecipient`, the sealed `NotificationMail` and its records (design D1) under `notification/domain`, and change `NotificationMailPort` to `send(NotificationMail)`; verify `HexagonalArchitectureTest` passes
- [x] 2.2 Remove `MailNotificationId` and `ClarificationNotificationType`, drop the interface from `ReminderType`; verify the project compiles once 2.3 and 2.4 are done
- [x] 2.3 Switch `ClarificationLifecycleNotificationAdapter` to build the typed clarification and ZEP error mails (same recipients, same names and texts as today); update `ClarificationLifecycleNotificationAdapterTest` to verify the typed mails and verify it passes
- [x] 2.4 Switch `SendScheduledRemindersService` to send `ReminderMail`; update `SendScheduledRemindersServiceTest` and verify it passes

## 3. Qute rendering in the mail adapter

- [x] 3.1 Create `templates/mail/layout.html` and the per-kind templates (design D3) with the current wording; add the `lineBreaks` template extension (design D4)
- [x] 3.2 Rewrite `QuarkusMailNotificationAdapter` to render via `@CheckedTemplate` and resolve the German subject per kind (design D2, D5), keeping subject prefix and inline logo; verify `mvn compile` validates all templates
- [x] 3.3 Add `QuarkusMailNotificationAdapterTest` (`@QuarkusTest`, `MockMailbox`) covering every reminder type and every clarification/ZEP mail kind: subject, greeting, key sentence, MEGA-Dash link where present, logo attachment, line breaks and escaping of `<` in clarification text and error message, the original ZEP mail rendered as unescaped HTML, and a clarification text taken from `ZepMailMessageParser` on a sample ZEP mail rendering without escaped markup (design D4); verify it passes
- [x] 3.4 Delete `src/main/resources/emails/`, the unused `mail.*` keys in `messages.properties` and all `mail.*` keys in `messages_en.properties`; verify `grep -r "emails/\|COMMENT_" src/main` finds nothing and the tests from 3.3 still pass

## 4. Code hygiene

- [x] 4.1 Run `mvn package -Prewrite-check`; if it reports drift, run `mvn rewrite:run` and re-run the check until the build passes
