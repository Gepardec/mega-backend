# Tasks

Each move is `git mv` of the class and its test, plus updated `package` lines and imports. Class names and logic stay the same (design decisions 1 and 3).

## 1. Architecture rules first

- [x] 1.1 Add `thirdPartyIntegrationsOnlyInSharedOutboundAdapter` to `HexagonalArchitectureTest` (design decision 4). Verify that `mvn test -Dtest=HexagonalArchitectureTest` fails on this rule and lists exactly the 19 classes from the design's Context table. Keep the rule uncommitted until group 4 makes it pass.
- [x] 1.2 Add `applicationServicesMustNotCallUseCases` to `HexagonalArchitectureTest`. Verify that it passes on the current code.

## 2. Move ZEP adapters

- [x] 2.1 Move to `shared/adapter/outbound/zep`, with their tests: the worktime ZEP adapters and mappers (`WorkTimeZepAdapter`, `WorkTimeBookingZepAdapter`, `WorkTimeBookingZepMapper`, `WorkTimeMealEntryZepAdapter`, `WorkTimeAbsenceZepAdapter`, `WorkTimeProjectTaskZepAdapter`, `WorkTimeProjectTaskZepMapper`, `WorkTimeRegularWorkingTimesZepAdapter`, `WorkTimeRegularWorkingTimesZepMapper`). Verify with `mvn test -Dtest='WorkTime*Zep*Test'`.
- [x] 2.2 Move to `shared/adapter/outbound/zep`, with their tests: `ZepEmployeeAdapter` and `ZepEmployeeMapper` (user), `ZepProjectAdapter` and `ZepProjectMapper` (project), `ProjectMembershipAdapter` (monthend), `ExpenseReceiptZepAdapter` (expense). Verify with `mvn test -Dtest='Zep*Test,ExpenseReceiptZepAdapterTest'` and a compiling build.
- [x] 2.3 Verify that `mvn test` passes, apart from the new third-party rule, which still lists only the Personio and mail classes. Commit the ZEP move.

## 3. Move Personio and mail adapters

- [x] 3.1 Move `PersonioEmployeeAdapter`, `PersonioProfileMapper` and `PersonioEmployeeAdapterTest` to `shared/adapter/outbound/personio`. Verify with `mvn test -Dtest=PersonioEmployeeAdapterTest`, then commit.
- [x] 3.2 Move `ImapZepMailboxAdapter` (monthend) and `QuarkusMailNotificationAdapter` (notification) to `shared/adapter/outbound/mail`, and delete the now-empty `expense/adapter/outbound` and `notification/adapter/outbound` packages. Verify that the clarification-notification and ZEP-mail tests (`ClarificationLifecycleNotificationAdapterTest`, `CreateClarificationFromZepMailServiceTest`) pass, then commit.

## 4. Lock in the rules

- [x] 4.1 Verify that `mvn test -Dtest=HexagonalArchitectureTest` passes, including both new rules. Verify that `grep -rlE "^import (jakarta\.mail|io\.quarkus\.mailer|com\.gepardec\.mega\.(zep|personio)\.)" src/main/java/com/gepardec/mega/hexagon` lists only files under `shared/adapter/outbound/`. Commit the architecture test.

## 5. Documentation, config and spec wording

- [x] 5.1 AGENTS.md:
  - Add the "Hexagon structure" subsection (topics, `shared`, one application, ports kept with their topic, third-party adapters in `shared/adapter/outbound/{zep,personio,mail}`, application services don't call use cases).
  - Extend the enforced-rules list with the two new rules, the persistence-privacy rule and the `@Transactional` rules.
  - Fix the Mapping section paths to `adapter/outbound` and `adapter/inbound/rest`.

  Verify that every rule listed as enforced has a matching test method in `HexagonalArchitectureTest`.
- [x] 5.2 `openspec/config.yaml`: remove the `<bounded-context>-<purpose>` spec-naming rule and reword the proposal rule to a topic prefix. Verify with `grep -niE "bounded|\bBC\b" openspec/config.yaml` (no matches) and with `openspec instructions proposal --change move-third-party-adapters-to-shared --json`, which should still parse.
- [x] 5.3 Edit the Purpose lines of the 13 main specs listed in design decision 5, plus the stale Purpose texts of `shared-user-project-refs` and `monthend-absent-employee-auto-completion`. Verify that `grep -rniE "bounded[- ]context|\bBCs?\b" openspec/specs` matches only requirement text that this change's deltas replace, and that `openspec validate --specs --strict` reports no more failing specs than before (30 of 59 already fail for unrelated reasons as of 2026-12-04).

## 6. Code hygiene

- [x] 6.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes.
