# Proposal

## Why

A clarification created by an employee is mailed to every lead of the project, even when it is only a note ("waiting for feedback on X"). Leads who are not concerned are confused, and the mail does not say which project or month it is about. At the same time the creator cannot resolve their own clarification, so purely informational notes stay open until a lead closes them, or the creator deletes them and the information is lost. Many notes are information, not requests, and the model has no way to say so.

## What Changes

- A clarification has a **kind**: `INFO` (a note for the record) or `CLARIFICATION` (something the other side has to act on). The caller may choose the kind on creation; if omitted, a subject employee writing about themselves creates `INFO` and a lead creates `CLARIFICATION`. ZEP-sourced and system-created clarifications are always `CLARIFICATION`; the note written during self-service preparation is `INFO`.
- **Info has no status**: it is never open or done, cannot be resolved, and stays editable and deletable by its creator. It never triggers a mail.
- **Any involved party resolves an open clarification, including its creator.** This also applies to system-created clarifications, which the subject employee can now resolve.
- **Mails only for clarifications of kind `CLARIFICATION`, never to the actor themselves:**
  - created by the subject employee: to every lead in the snapshot;
  - created by a lead for an employee: to the subject employee;
  - created by a lead at project level (new, previously no mail): to the other leads in the snapshot;
  - deleted: to the same recipients as on creation;
  - resolved: to the creator, unless the creator resolved it or the creator is the system actor.
- **No mail on text edits** (**BREAKING** for recipients: the "updated" mail is no longer sent).
- Mail context: project name, month, subject employee, the other recipients of the same mail (with "any of you can resolve it"), and for resolution the resolver and resolution note. The "mark as done in MEGA-Dash" hint appears only where the recipient has to act.
- REST: the create request accepts an optional `kind`; overview entries expose `kind`, and `status` is `null` for info notes (**BREAKING** for API consumers that treat `status` as non-null; only `mega-frontend-v2` consumes it).
- Existing clarifications become kind `CLARIFICATION` and keep their status.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `monthend-clarifications`: adds the kind with its defaults, the status-less info note, creator resolution, resolution of system-created clarifications by the subject employee, and richer clarification events.
- `notification-clarification-lifecycle`: replaces the recipient rules with kind-based rules, adds project-level notifications, drops the edit notification, and defines the mail context.
- `monthend-status-overview`: overview entries carry the kind; `canResolve` follows the new resolution rule; info notes have no status.
- `monthend-rest-api`: clarification creation accepts a kind; the resolve and edit capabilities follow the new rules.
- `monthend-self-service-preparation`: the preparation note is created as an info note.

## Impact

- Depends on `notification-qute-templates` (typed mails and Qute templates); implement after it.
- Code: `MonthEndClarification` and the clarification services in `monthend/application`, `ClarificationCreatedEvent`, `ClarificationCompletedEvent`, `ClarificationDeletedEvent` (`ClarificationUpdatedEvent` is removed), `ClarificationLifecycleNotificationAdapter`, `MonthEndRestMapper`, the clarification entity and mapper, mail templates and records from `notification-qute-templates`.
- Database: new Liquibase changeset adding a non-null `kind` column (existing rows `CLARIFICATION`) and making `status` nullable on `monthend_clarification`.
- OpenAPI: `CreateClarificationRequest.kind` (optional), `MonthEndOverviewClarificationEntry.kind` (required), `status` becomes nullable, new `MonthEndClarificationKind` enum.
- Frontend (`mega-frontend-v2`): show and choose the kind, handle `status: null`; the resolve button follows `canResolve` and needs no extra logic.
