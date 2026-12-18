# Design

## Context

- Builds on `notification-qute-templates`: the mail port takes typed mails (`ClarificationCreatedMail`, `ClarificationUpdatedMail`, `ClarificationDeletedMail`, `ClarificationCompletedMail`) rendered by Qute templates under `templates/mail/`.
- `MonthEndClarification` is a record with non-null `status`; `canBeResolvedBy` excludes the creator and has a special branch for `SystemActor.USER_ID`. `canEditText`/`canDelete` require `isOpen()`.
- The clarification events carry neither month nor project (the main spec already claims they do), and `ClarificationCompletedEvent` lacks the resolution note. Only `CreateMonthEndClarificationService` and `PersistZepClarificationService` fire a created event; self-service preparation and absent-employee auto-completion create clarifications silently.
- `ClarificationLifecycleNotificationAdapter` resolves names with `GetUserUseCase`; project names are available through `GetProjectReferencesUseCase.execute(Set<ProjectId>, YearMonth)`.
- `monthend_clarification.status` is `NOT NULL`; latest changelog is `017-...` in `db/changelog/hexagon/`.
- The frontend reads `canResolve`, `canEditText`, `canDelete` from the overview entry (`MonthEndRestMapper`).

## Goals / Non-Goals

**Goals:**
- Kind on the aggregate with domain-owned defaults, status-less info notes, the new resolve rule, and the recipient rules from the specs.
- Mail context from enriched events, without notification querying monthend.

**Non-Goals:**
- Changing the kind after creation, digest mails, "unread" markers in the dashboard, deep links into the dashboard.
- Notifying clarifications created by self-service preparation or absent-employee auto-completion (unchanged: no event, no mail).

## Decisions

### D1: One aggregate with a `kind` field, `status` absent for info

`MonthEndClarification` gains `MonthEndClarificationKind kind` (`INFO`, `CLARIFICATION`). The constructor enforces: `INFO` ⇒ `status`, `resolvedBy`, `resolvedAt`, `resolutionNote` are null; `CLARIFICATION` ⇒ `status` non-null and the existing resolution-state checks. `isOpen()` is true only for an open `CLARIFICATION`.

Rules:
- `canBeResolvedBy(actor)`: `kind == CLARIFICATION && isOpen() && isInvolved(actor) && !SystemActor.USER_ID.equals(actor)`. The system-actor branch and the creator exclusion go away. `resolve` on an info note throws `DomainException(ErrorCode.CLARIFICATION_NOT_RESOLVABLE)` (new, category `CONFLICT` → 409); on an open clarification by a non-involved actor still `FORBIDDEN`.
- `canEditText(actor)`: creator, not ZEP, and (`INFO` or open).
- `canDelete(actor)`: creator, not system actor, and (`INFO` or open).
- `requireDeletableBy(actor)`: a `DONE` clarification throws `DomainException(ErrorCode.CLARIFICATION_CLOSED)`, otherwise `!canDelete(actor)` throws `FORBIDDEN`; the same order as `editText`. `DeleteMonthEndClarificationService` delegates to it instead of checking creator and status itself.

Alternative: two record types (`MonthEndInfoNote`, `MonthEndClarification`) under a sealed interface. Rejected: repository, overview query, events and REST mapping would all have to handle both; the only difference is the resolution lifecycle, which a guarded field expresses with less code.

### D2: Defaults live in the factory

`MonthEndClarification.create(..., MonthEndClarificationKind requestedKind, ...)` accepts `null` and resolves it: creator equals subject employee → `INFO`, otherwise `CLARIFICATION`. `PersistZepClarificationService` and `createBySystem` always pass `CLARIFICATION`; `PrematureMonthEndPreparationService` passes `INFO`. `CreateMonthEndClarificationUseCase.execute` gets the optional kind from the REST request. `MonthEndClarification` keeps this one `create` factory and `createBySystem`; the overloads without a kind are removed.

Alternative: frontend sends the kind always. Rejected: the rule "employee notes are info" is a domain rule and must hold for every client.

### D3: Events carry the clarification

```
ClarificationCreatedEvent(clarification)
ClarificationDeletedEvent(clarification)           // the clarification as it was before deletion
ClarificationCompletedEvent(clarification)         // resolved: carries resolver and resolution note
```

The events wrap the aggregate instead of copying its fields: kind, creator, subject employee, month, project, lead snapshot, text, and for resolution the resolver and note are all on `MonthEndClarification`. This is one application, so notification may read another topic's domain model (see AGENTS.md). Editing the text fires no event; `ClarificationUpdatedEvent` is removed, since nothing observes it. Alternative: a flat event per case with its own field list plus a factory. Rejected: four near-identical field lists to keep in sync.

### D4: Recipient rules as a notification domain service

`notification/domain/service/ClarificationMailRecipientPolicy` (pure, unit-tested) answers `Set<UserId> creationRecipients(MonthEndClarification)`, `Set<UserId> deletionRecipients(MonthEndClarification)` and `Optional<UserId> resolutionRecipient(MonthEndClarification)`. It takes the clarification because the events carry it; the adapter does not unpack its fields. Deletion reuses the creation recipients without the ZEP exclusion. The adapter observes created, deleted and completed events, asks the policy, resolves users (`GetUserUseCase`) and project name (`GetProjectReferencesUseCase`), and sends one mail per recipient. The observer for `ClarificationUpdatedEvent` is removed.

Alternative: keep the branching in the adapter. Rejected: the rules are now the core of this change and deserve plain unit tests without mocks.

### D5: Mail records and templates

```
record ClarificationMailContext(String projectName, YearMonth month, String creatorName,
                                String subjectEmployeeName /* nullable */, String text)
ClarificationCreatedMail(MailRecipient recipient, ClarificationMailContext context,
                         List<String> coRecipientNames)
ClarificationDeletedMail(MailRecipient recipient, ClarificationMailContext context,
                         List<String> coRecipientNames)
ClarificationCompletedMail(MailRecipient recipient, ClarificationMailContext context,
                           String resolverName, String resolutionNote /* nullable */)
```

`ClarificationUpdatedMail`, its template and its subject are removed. Templates show project, month (German month name via a template extension), creator, subject employee if present, text, `{#if coRecipientNames}` the co-recipient line with "jede:r von euch kann sie erledigen", and the MEGA-Dash call to action only in the creation template. Subjects gain the project, e.g. `MEGA: Anmerkung von <creator> zu <project>` (see D8 for where subjects live).

### D6: API contract sketch

- `POST /monthend/clarifications` (tag `monthend`, role employee, unchanged): request `CreateClarificationRequest` gains `kind: MonthEndClarificationKind`, optional, not nullable. Response unchanged shape plus fields below. 400 for unknown enum value.
- `MonthEndOverviewClarificationEntry` (overview, create, update, resolve responses): new `kind: MonthEndClarificationKind`, required, non-null; `status: MonthEndClarificationStatus` becomes nullable ("null for info notes"); descriptions of `canResolve`, `canEditText`, `canDelete` updated to the rules in D1.
- New schema `MonthEndClarificationKind: enum [INFO, CLARIFICATION]`.
- `POST /monthend/clarifications/{id}/resolve`: new error 409 `CLARIFICATION_NOT_RESOLVABLE` for info notes. No paths removed.

### D7: Persistence

Changeset `018-clarification-kind.yaml`: add `kind varchar(32) NOT NULL DEFAULT 'CLARIFICATION'`, then `dropNotNullConstraint` on `status`. Entity gets `@Enumerated(STRING) kind` and `status` nullable; MapStruct mapper maps the new field.

### D8: Subjects live in the mail adapter, no message bundle

`QuarkusMailNotificationAdapter.subjectOf` builds every subject in code: clarification and ZEP-error subjects with `String.formatted`, reminder subjects through an exhaustive `switch` over `ReminderType` inside the adapter. A missing subject is then a compile error instead of a `MissingResourceException`, and `ResourceBundle`/`MessageFormat` go away. `messages.properties` and `messages_en.properties` are deleted from `src/main/resources` and `src/test/resources`: the bundle was only read for `Locale.GERMAN`, so `messages_en` was never used, the `warning.*` and `error.empty-file` keys have no readers, and the stale test copies shadowed the main bundle on the test classpath. `ValidationMessages.properties` and `ValidationMessages_en.properties` are deleted too: no constraint references their keys, which belong to REST resources that no longer exist, so Hibernate Validator falls back to its built-in messages.

Alternative: a subject field on `ReminderType`. Rejected: German mail wording is presentation and belongs next to the templates, not in the domain enum.

`ClarificationLifecycleNotificationAdapter.loadUser` drops its role label (and the `SUBJECT_EMPLOYEE`/`CREATOR`/`RESOLVER` constants); the user id in the exception message is enough.

## Risks / Trade-offs

- [Frontend breaks on `status: null`] → only info notes have null status and none exist before the frontend can create them; deploy the frontend change before or together with announcing the feature. Existing rows are `CLARIFICATION`.
- [Employees who need an answer forget to switch to "Klärung" and the leads never get a mail] → accepted; the note is still visible in the dashboard, which leads must check during month-end. Revisit with an "unread" marker if it happens.
- [A non-creator deleting a done clarification now gets 409 instead of 403] → only the error code changes; the deletion is still rejected.
- [Leads lose the mail when an employee edits a clarification] → intended (decision: edits are mostly typo fixes); the current text is in the dashboard.
- [Project-level clarifications now produce mails that did not exist before] → limited to the other leads, and only for kind `CLARIFICATION`.

## Migration Plan

1. Deploy backend with changeset 018; existing clarifications become `CLARIFICATION` with unchanged status, so behaviour for them is the new recipient rules only.
2. Deploy `mega-frontend-v2` with kind selection (default by direction) and handling of `status: null`.
3. Rollback: revert the backend; the `kind` column can stay (default value), but info notes created meanwhile would violate the old `status NOT NULL` assumption, so rollback after info notes exist requires converting them to `CLARIFICATION`/`DONE` first.
