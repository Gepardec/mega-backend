# Tasks

Prerequisite: `notification-qute-templates` is implemented.

## 1. Domain: kind, info notes, resolve rule

- [x] 1.1 Add `MonthEndClarificationKind` and the `kind` field to `MonthEndClarification` with the invariants, the default in `create`, and the new `canBeResolvedBy` / `canEditText` / `canDelete` rules (design D1, D2); add `ErrorCode.CLARIFICATION_NOT_RESOLVABLE` (`CONFLICT`); extend `MonthEndClarificationTest` for defaults, info without status, info not resolvable, creator resolves, subject employee resolves system-created, system actor cannot resolve, info edit/delete by creator; verify it passes
- [x] 1.2 Pass `CLARIFICATION` from `PersistZepClarificationService` and `createBySystem`, `INFO` from `PrematureMonthEndPreparationService`; update `PersistZepClarificationServiceTest`, `CompleteTasksForAbsentEmployeeServiceTest` and `PrematureMonthEndPreparationServiceTest` to assert the kind; verify they pass

## 2. Persistence

- [x] 2.1 Add `db/changelog/hexagon/018-clarification-kind.yaml` (design D7) and include it in `db/changelog-master.xml`; add `kind` to `MonthEndClarificationEntity`, make `status` nullable, map it in `MonthEndClarificationMapper`; extend `MonthEndClarificationRepositoryAdapterTest` with a round trip of an info note and a clarification; verify it passes

## 3. Events

- [x] 3.1 Make the four clarification events carry the aggregate (design D3); fire them from the create, update, complete, delete and ZEP persist services; update the corresponding service tests to assert the event content; verify they pass

## 4. REST API

- [x] 4.1 Write the OpenAPI changes from design D6 (`MonthEndClarificationKind`, `CreateClarificationRequest.kind`, `MonthEndOverviewClarificationEntry.kind`, nullable `status`, flag descriptions, 409 on resolve); generate the API interfaces with `mvn generate-sources` and compare them with the sketch
- [x] 4.2 Pass the optional kind from the create endpoint into `CreateMonthEndClarificationUseCase`, map `kind` and nullable `status` in `MonthEndRestMapper`; extend `MonthEndRestMapperTest` and the REST tests for create with and without kind, unknown kind (400), overview entry of an info note, resolving an info note (409), creator resolving their own clarification; verify they pass

## 5. Notification

- [x] 5.1 Add `ClarificationMailRecipientPolicy` in `notification/domain/service` (design D4) with a plain unit test covering every scenario of the notification spec delta (info → none, employee → all leads, lead → employee, project-level → other leads, only lead → none, ZEP creation → none, ZEP deletion → employee, resolution → creator unless self or system); verify it passes
- [x] 5.2 Change the clarification mail records to carry `ClarificationMailContext`, co-recipient names, resolver and note; remove `ClarificationUpdatedMail` (design D5)
- [x] 5.3 Rewrite `ClarificationLifecycleNotificationAdapter` to use the policy, resolve user and project names, and drop the update observer; update `ClarificationLifecycleNotificationAdapterTest` to verify recipients and mail content per event; verify it passes
- [x] 5.4 Update the creation, deletion and completion templates and subjects (design D5), delete the update template and subject; extend `QuarkusMailNotificationAdapterTest` with project, German month name, co-recipient line, resolver and note, and the call to action only in the creation mail; verify it passes

## 6. Cleanup after review

- [x] 6.1 Remove `ClarificationUpdatedEvent`, its `Event<>` injection and `fire` in `UpdateMonthEndClarificationService`, and the mock in `UpdateMonthEndClarificationServiceTest` (design D3); verify it passes
- [x] 6.2 Remove the `MonthEndClarification.create` overloads without a kind and move their test callers to the remaining factory (design D2); verify the affected tests pass
- [x] 6.3 Add the aggregate's deletion check and let `DeleteMonthEndClarificationService` delegate to it (design D1); extend `MonthEndClarificationTest` (done → closed, non-creator, system-created, info note) and adjust `DeleteMonthEndClarificationServiceTest`; verify they pass
- [x] 6.4 Let `ClarificationMailRecipientPolicy` take the clarification (design D4); build clarifications in `ClarificationMailRecipientPolicyTest` and pass `event.clarification()` from the adapter; verify the policy and adapter tests pass
- [x] 6.5 Build all mail subjects in `QuarkusMailNotificationAdapter` (exhaustive switch over `ReminderType` for reminders), delete `messages.properties` and `messages_en.properties` in main and test resources (design D8); assert every subject in `QuarkusMailNotificationAdapterTest`; verify it passes
- [x] 6.6 Remove the role constants and parameter from `ClarificationLifecycleNotificationAdapter.loadUser` (design D8); verify `ClarificationLifecycleNotificationAdapterTest` passes
- [x] 6.7 Delete `ValidationMessages.properties` and `ValidationMessages_en.properties` (design D8); verify the build passes

## 7. Code hygiene

- [x] 7.1 Run `mvn package -Prewrite-check`; if it reports drift, run `mvn rewrite:run` and re-run the check until the build passes

## Workflow follow-up

- Coordinate the `mega-frontend-v2` change (kind selection with direction-based default, `status: null` for info notes) before announcing the feature.
