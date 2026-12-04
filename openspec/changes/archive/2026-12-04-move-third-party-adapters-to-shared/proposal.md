# Proposal

## Why

Since `remove-cross-context-bridge-ports`, the hexagon works as one application. Topic folders (user, project, worktime, monthend, expense, notification, shared) each keep a small hexagon inside, but they are navigation, not boundaries. Two things still suggest separate bounded contexts:

1. **Wording.** AGENTS.md says nothing about how topics relate. `openspec/config.yaml` and the specs still say "bounded context" and "BC". One spec requirement still describes a port that was removed.
2. **Third-party sprawl.** Integration code for ZEP, Personio and mail is spread over the outbound adapters of five topics: 19 classes, including `ProjectMembershipAdapter` and `ImapZepMailboxAdapter` in monthend, `ZepEmployeeAdapter` and `PersonioEmployeeAdapter` in user, and the mail adapter in notification. Nothing stops a new feature from adding one more.

This change puts all third-party adapters in one place, `shared`, and has tests enforce that. It also writes down the rules that remain and removes the wording about separate contexts.

## What Changes

- **Move the third-party adapters to `shared/adapter/outbound/`:**
  - `zep/`: every ZEP REST/SOAP adapter and its MapStruct mappers, from user, project, worktime, monthend and expense
  - `personio/`: the Personio employee adapter and its mapper
  - `mail/`: the IMAP ZEP-mailbox adapter (monthend) and the Quarkus mailer adapter (notification)

  Their tests move with them. Class names, port names and logic stay the same.
- **Ports stay where they are**, in the topic whose domain types they return. Only the implementations move. Renaming ZEP ports by capability is a separate follow-up.
- **New architecture tests:**
  - Only the shared outbound adapter may use the legacy ZEP and Personio integration code or the mail APIs.
  - Application services never call inbound use cases.
- **Write down the rules for topics.** They form one application: a topic may use another topic's domain model, repositories and outbound ports. Ports to a third-party system belong to the topic that needs them, and their implementations live in the shared adapter.
- **Wording:**
  - AGENTS.md gets a short section on the topic layout and the rules above.
  - Its stale `infrastructure/persistence` and `infrastructure/http` mapper paths are corrected.
  - `openspec/config.yaml` loses the `<bounded-context>-<purpose>` spec-naming rule.
  - Spec texts say "topic" or name the topic directly, instead of "BC" or "bounded context".
- **Remove the stale user-aggregate requirement** about a month-end completion port. That port was removed in the previous change, and the release-date spec already covers the behaviour.
- No change to REST, persistence, configuration keys or runtime behaviour.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `hexagon-layer-constraints`: add the tested rules "third-party systems are reached only from the shared outbound adapter" and "application services do not call inbound use cases".
- `hexagon-boundary-conventions`: add "topics form one application" and "third-party ports belong to the topic that needs them; their implementations live in the shared adapter".
- `monthend-zep-mail-processing`:
  - The IMAP mailbox adapter now lives in the shared mail adapter, no longer in monthend.
  - The "monthend BC" wording goes.
- `notification-clarification-lifecycle`: the mail port stays in notification, and its implementation lives in the shared mail adapter. The "notification BC" wording goes.
- `monthend-clarifications`: the "notification BC" wording goes from the ZEP-mail-failure requirement.
- `monthend-absent-employee-auto-completion`: the "BC" wording goes.
- `notification-reminder-scheduling`: the "BC" wording goes.
- `worktime-absences`: the "BC" wording goes.
- `worktime-bookings`: the "bounded context" wording goes.
- `user-aggregate`: remove the stale month-end completion port requirement.

## Impact

- **Code:**
  - 19 classes move from five topics' `adapter/outbound` packages to `shared/adapter/outbound/{zep,personio,mail}`.
  - 10 test classes move with them.
  - Two new ArchUnit rules are added to `HexagonalArchitectureTest`.
- **Docs and config:** AGENTS.md and `openspec/config.yaml`. The Purpose lines of 13 main specs are edited directly, because Purpose text can't be changed through a delta.
- **Unchanged:** ports, domain, application services, inbound adapters, REST contract, Liquibase, and application configuration (the mail adapters load their templates and config independently of their package).
- **Merge risk:** low. Only the moved files and their imports change, but open branches that touch these adapters will need a rebase.
