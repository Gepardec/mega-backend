# Proposal

## Why

The hexagon is split into "bounded contexts" (user, project, worktime, monthend, expense, notification), but they share one vocabulary, one team, one deployable and one database. "User" and "Project" mean the same thing everywhere. Even so, every consumer has its own port, adapter and often mapper and projection type, just to read `User` or `Project` or to reach another context's port. That adds up to about 30 production files and 8 adapter test classes. Most of these bridges only copy data across, and several already go around the boundary: application services import `UserRepository` directly, and one adapter uses another context's JPA entity. This change is step one of treating the hexagon as one application. It removes the bridge layer and leaves the package layout as it is. The package move is a separate step two.

## What Changes

- Remove the per-consumer snapshot ports, adapters and mappers. Application services read users and projects through the existing user and project repository ports:
  - worktime user/project snapshot
  - monthend user/project snapshot
  - expense employee snapshot
- Remove the projection types that only restate an aggregate (the month-end project snapshot and the expense employee). Month-end domain models and services work with `Project` directly.
- Keep `UserRef` and `ProjectRef` as reference value types for read models and REST responses. They are created from the aggregates instead of by consumer-specific mappers.
- Replace the lookup port that resolves a lead's `UserId` from a ZEP username (it reads the user JPA entity directly) with the user repository's existing username lookup.
- Remove the ports that pass calls to another context's port or use case, and use the target port directly:
  - worktime vacation balance → Personio port
  - expense credit card status → Personio port
  - month-end employee absences → ZEP absence port, instead of calling a worktime use case
- Remove the reverse "payroll month completion" port. The release-date auto-update reads month-end tasks through the task repository. The rule for "all tasks of an employee are done" moves into the month-end domain.
- Split the worktime expected-working-days adapter:
  - Fetching regular working times from ZEP stays behind a ZEP port.
  - The expected-days and expected-hours calculation moves into the domain.
  - The user is read through the user repository.
- Move "active in month" filtering to the repositories (bulk queries) and to the aggregates' own `isActiveIn` rule (single lookups). It no longer lives inside per-consumer adapters.
- Update the architecture conventions:
  - Drop the requirements for dedicated read-model and identity-lookup ports between contexts.
  - Add a rule that code reads another aggregate through that aggregate's repository and never through its persistence entities.
  - Keep identifier-based references between aggregates.
- No REST, persistence or scheduling behaviour changes. OpenAPI and Liquibase stay as they are.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `hexagon-boundary-conventions`: drop the dedicated identity-lookup boundary; replace "explicit read-model port" with reading the owning aggregate through its repository; ban use of another aggregate's persistence entities from outside its repository adapter.
- `shared-user-project-refs`: `UserRef` is the reference type for read models and REST responses, no longer the only way code outside `user` may see a user; remove the requirement that activeness filtering happens inside snapshot adapters.
- `project-aggregate`: remove the month-end project snapshot read model from the aggregate requirement.
- `system-actor`: state the exclusion from active-user queries and the "MEGA System" display rule without naming the month-end snapshot port.
- `monthend-employee-project-context`: state context validation against active projects and users without naming snapshot ports.
- `monthend-absent-employee-auto-completion`: replace the dedicated month-end absence port, which wraps a worktime use case, with the qualifying-absence rule owned by month-end.
- `project-leads-sync`: resolve lead usernames against the stored users without naming a lookup port.

## Impact

- **Production code, removed:**
  - Ports: `WorkTimeUserSnapshotPort`, `WorkTimeProjectSnapshotPort`, `WorkTimeExpectedWorkingDaysPort`, `WorkTimeVacationBalancePort`, `MonthEndUserSnapshotPort`, `MonthEndProjectSnapshotPort`, `MonthEndEmployeeAbsencePort`, `ExpenseEmployeeSnapshotPort`, `ExpenseCreditCardPort`, `UserIdentityLookupPort`, `PayrollMonthCompletionPort`
  - Their adapters and the snapshot mappers
  - Domain models `MonthEndProjectSnapshot` and `ExpenseEmployee`
- **Production code, changed:** about 20 application services and domain services in worktime, monthend, expense, project and user that used the removed ports, plus the monthend and worktime REST resources and the `AbsentEmployeeMonthEndScheduler`.
- **New:** the "active in month" query methods on the user and project repositories, a ZEP regular-working-times port and adapter, and a domain calculation for expected working days.
- **Tests:** 8 adapter test classes are deleted or moved into domain and repository tests. About 18 test classes that mock the removed ports switch to the repository and ZEP ports.
- **Unchanged:**
  - `ProjectMembershipAdapter`, the ZEP project assignment port: it talks to ZEP, it isn't a bridge between contexts.
  - Notification's use of month-end events.
  - REST contracts and the database schema.
