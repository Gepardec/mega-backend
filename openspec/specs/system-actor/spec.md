# System Actor

## Purpose

Defines the MEGA application's first-class system actor identity: its stable UUID constant, its `Role.SYSTEM` designation, and the rules governing how it is excluded from human-user queries and rendered in REST responses.

## Requirements

### Requirement: The MEGA application has a first-class system actor identity
The system SHALL define a `Role.SYSTEM` value in the shared `Role` enum. A well-known system actor row SHALL be seeded in `users` via Liquibase with a stable, well-known UUID. The system actor's `UserId` SHALL be exposed as `SystemActor.USER_ID` in `com.gepardec.mega.hexagon.shared.domain.model`. The system actor SHALL have no ZEP username, no email, no Personio ID, and no employment periods.

#### Scenario: System actor row is present after migration
- **WHEN** the Liquibase changelog has been applied
- **THEN** `users` contains exactly one row with `Role.SYSTEM`
- **THEN** that row's UUID matches the `SystemActor.USER_ID` constant

### Requirement: REST adapters resolve SystemActor.USER_ID to a display name without a user snapshot lookup
The system SHALL handle `SystemActor.USER_ID` as a special display case in REST adapters that resolve actor identifiers (e.g., `completedBy`, `createdBy`). The display name SHALL be "MEGA System". No user lookup SHALL be made for `SystemActor.USER_ID`.

#### Scenario: completedBy SystemActor.USER_ID renders as MEGA System
- **WHEN** a REST adapter resolves the `completedBy` field of a task completed by the system
- **THEN** the response contains display name "MEGA System"
- **THEN** no user lookup is issued for `SystemActor.USER_ID`

### Requirement: System actor is excluded from month-scoped user reads
The system SHALL never return the system actor from any read that resolves the users active in a given month. Because the system actor has no employment periods, it is never active in any month.

#### Scenario: System actor does not appear among a month's active users
- **WHEN** month-end tasks are generated for a month, or the absent-employee auto-completion runs for a month
- **THEN** the system actor is not among the users considered for that month
- **THEN** no month-end task is generated with the system actor as subject employee
