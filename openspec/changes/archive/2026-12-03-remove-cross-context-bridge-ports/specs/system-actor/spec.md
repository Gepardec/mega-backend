## MODIFIED Requirements

### Requirement: REST adapters resolve SystemActor.USER_ID to a display name without a user snapshot lookup
The system SHALL handle `SystemActor.USER_ID` as a special display case in REST adapters that resolve actor identifiers (e.g., `completedBy`, `createdBy`). The display name SHALL be "MEGA System". No user lookup SHALL be made for `SystemActor.USER_ID`.

#### Scenario: completedBy SystemActor.USER_ID renders as MEGA System
- **WHEN** a REST adapter resolves the `completedBy` field of a task completed by the system
- **THEN** the response contains display name "MEGA System"
- **THEN** no user lookup is issued for `SystemActor.USER_ID`

## ADDED Requirements

### Requirement: System actor is excluded from month-scoped user reads
The system SHALL never return the system actor from any read that resolves the users active in a given month. Because the system actor has no employment periods, it is never active in any month.

#### Scenario: System actor does not appear among a month's active users
- **WHEN** month-end tasks are generated for a month, or the absent-employee auto-completion runs for a month
- **THEN** the system actor is not among the users considered for that month
- **THEN** no month-end task is generated with the system actor as subject employee

## REMOVED Requirements

### Requirement: System actor is excluded from active user snapshot queries
**Reason**: Its scenario is written against the removed month-end user snapshot port.
**Migration**: Replaced by "System actor is excluded from month-scoped user reads", which keeps the same behaviour.
