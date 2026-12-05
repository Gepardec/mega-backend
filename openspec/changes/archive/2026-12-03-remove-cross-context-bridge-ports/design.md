# Design

## Context

See proposal.md (Why) for the motivation. Current shape of the code being changed:

- **Snapshot bridges.** Each consumer has an outbound port plus an adapter that injects `UserRepository` or `ProjectRepository`. The adapter applies `User.isActiveIn(month)` or `Project.isActiveIn(month)`, then maps the result to `UserRef`, `ProjectRef`, `MonthEndProjectSnapshot` or `ExpenseEmployee` through a dedicated MapStruct mapper:
  - worktime: user and project snapshots
  - monthend: user and project snapshots
  - expense: employee snapshot
- **Delegating bridges.** These adapters only call another context's port or use case:
  - `WorkTimeVacationBalanceAdapter` → `PersonioEmployeePort`
  - `ExpenseCreditCardAdapter` → `PersonioEmployeePort`
  - `MonthEndWorkTimeAbsenceAdapter` → `GetEmployeeAbsencesUseCase`, then filters out home office and external training
  - `PayrollMonthCompletionAdapter` (monthend) implements a port declared in `user`. It groups month-end tasks per subject employee.
- **`UserIdentityLookupAdapter`** (project) queries `UserPanacheRepository` and `UserEntity` directly.
- **`WorkTimeExpectedWorkingDaysAdapter`** does three jobs:
  1. loads the `User`
  2. fetches regular working times from ZEP through the legacy `RegularWorkingTimesService`, with manual mapping
  3. calculates expected working days and hours

  Only step 1 is a bridge. Step 3 is domain logic sitting in an adapter.
- **Two inbound adapters use the snapshot ports.** `MonthEndResource` turns task and clarification IDs into `ProjectRef`/`UserRef`. `AbsentEmployeeMonthEndScheduler` loops over the month's active users.
- **`ClarificationLifecycleNotificationAdapter`** (inbound) already injects `UserRepository` directly.

Constraints:

- `HexagonalArchitectureTest` layer rules: domain → application → adapter, and MapStruct mappers only in adapters.
- AGENTS.md mapping rule (MapStruct only).
- Injected `Clock`.
- No change to the REST contract or the database schema.

## Goals / Non-Goals

**Goals:**

- Application services read `User` and `Project` through `UserRepository` and `ProjectRepository`. They use other ports (ZEP, Personio, month-end task repository) directly, without a per-consumer wrapper.
- Inbound adapters read users and projects only through inbound query use cases.
- Logic now inside the removed adapters moves into domain code:
  - qualifying absences
  - "all tasks done" per employee
  - expected working days and hours
  - credit card status from the Personio profile
- Behaviour stays the same, except for one fix (decision 7).

**Non-Goals:**

- Moving packages or dissolving the context folders (step two).
- Changing `ProjectMembershipAdapter` or the ZEP project assignment port.
- Changing how notification reacts to month-end CDI events.
- Changing how repositories query the database for "active in month". The in-memory filter stays.
- Adding a rule for the dependency direction between modules.

## Decisions

### 1. Application services use the owning repository; no replacement read ports

Every consumer of a snapshot port switches to `UserRepository` and `ProjectRepository`. Monthend domain models and services use `Project` instead of `MonthEndProjectSnapshot`:

- `MonthEndProjectContext`
- `MonthEndEmployeeProjectContext`
- `MonthEndTaskPlanningService`

The only renamed field is `leadIds` → `leads`. `ExpenseEmployee` is replaced by `User`.

*Alternative:* one shared "directory" port for all consumers. Rejected because it rebuilds the bridge under a new name.

### 2. Month-scoped activeness: repository bulk reads plus the aggregate rule

- Add `findActiveIn(YearMonth)` to `UserRepository` and `ProjectRepository`. The adapters implement it as `findAll()` filtered by the aggregate's `isActiveIn`, which is what the snapshot adapters do today. That keeps query behaviour and performance the same.
- Single lookups use `findById(...).filter(x -> x.isActiveIn(month))`.
- `findByZepUsernames` and `findAllByLead` callers apply the same filter.

The month-end display lookup's special rule stays inside the new user-reference query (decision 3): the system actor is kept even though it is inactive.

*Alternative:* filter in every service after `findAll()`. Rejected, because the same filter would be repeated and easy to forget.

### 3. Inbound adapters read through query use cases owned by user and project

New or extended inbound ports, with an `@ApplicationScoped` `*Service` implementation each:

| Port | Owner | Method | Used by |
|---|---|---|---|
| `GetActiveUsersUseCase` (extended) | user | `getActiveUsers(YearMonth month)` | `AbsentEmployeeMonthEndScheduler` |
| `GetUserReferencesUseCase` | user | `getReferences(Set<UserId> ids, YearMonth month)` → `List<UserRef>`, keeps users active in the month plus the system actor | `MonthEndResource` |
| `GetUserUseCase` | user | `findById(UserId)` → `Optional<User>` | `ClarificationLifecycleNotificationAdapter` (replaces its direct `UserRepository` use) |
| `GetProjectReferencesUseCase` | project | `getReferences(Set<ProjectId> ids, YearMonth month)` → `List<ProjectRef>` | `MonthEndResource` |

`getActiveUsers(YearMonth)` reuses the existing sorting. The existing no-argument method delegates to it with the previous payroll month.

The resolution step stays in the REST adapter, matching the earlier decision that turning IDs into display names belongs there. Only its source changes.

*Alternatives:* inbound adapters inject repositories directly (fewer files, but driving adapters would skip the use case layer), or application services return refs (changes many signatures). Both rejected; the choice was confirmed with the user.

### 4. `UserRef` and `ProjectRef` come from the aggregates

- `User.toRef()` returns `new UserRef(id, name, zepUsername)`.
- `Project.toRef()` returns `new ProjectRef(id, zepId, name)`.

These replace `WorkTimeUserSnapshotMapper`, `MonthEndUserSnapshotMapper` and `WorkTimeProjectSnapshotMapper`. This is a deliberate exception to "always MapStruct": the conversion stays inside the domain, not between layers, and ArchUnit doesn't allow MapStruct mappers outside adapters.

*Alternatives:* a shared mapper injected into services (needs an ArchUnit exception), or dropping the ref types (bigger change). Rejected; confirmed with the user.

### 5. Delegating bridges become direct port use plus domain rules

- **Vacation balance.** `GetEmployeeAbsenceSummaryService` calls `PersonioEmployeePort.findAvailableVacationDays(user.personioId())` when `personioId` is present, otherwise `Optional.empty()`, as today.
- **Credit card status.** `GetReceiptSummaryService` calls `PersonioEmployeePort.findProfileByEmail(email)`. A static `CreditCardStatus.of(Optional<PersonioProfile>)` in the expense domain turns the profile into HAS_CARD, NO_CARD or UNKNOWN.
- **Absences.** `CompleteTasksForAbsentEmployeeService` loads the user, calls `WorkTimeAbsenceZepPort.fetchAbsencesForEmployee(zepUsername, month)`, and passes the result to a new monthend domain service, for example `FullMonthAbsencePolicy`. That service owns two rules: which absence types qualify, and whether every working day is covered. The latter moves there from the application service. Monthend no longer calls `GetEmployeeAbsencesUseCase`.
- **Release-date auto-update.** `AutoUpdateReleaseDatesService` calls `MonthEndTaskRepository.findByMonth(month)`. The "employees whose tasks are all DONE" grouping becomes a monthend domain service method, for example `MonthEndTaskCompletion.employeesWithAllTasksDone(List<MonthEndTask>)`.
- **Lead sync.** `SyncProjectLeadsService` calls `UserRepository.findByZepUsername(username).map(User::id)`.

### 6. Split the expected-working-days adapter

- New outbound port `WorkTimeRegularWorkingTimesZepPort.fetch(ZepUsername)` → `RegularWorkingTimes`.
- Its adapter wraps the legacy `RegularWorkingTimesService`. The `ZepRegularWorkingTimes` → `RegularWorkingTime` conversion moves into a MapStruct mapper, with a `default` helper for converting decimal hours to `Duration`.
- New worktime domain service `ExpectedWorkingTime` with two methods, each taking the `User`, the `RegularWorkingTimes` and the month:
  - `expectedWorkingDays(...)` → `Set<LocalDate>`
  - `expectedWorkingHours(...)` → `Optional<Map<LocalDate, Duration>>`

  The adapter's logic moves over unchanged, including the per-day schedule resolution from #839.
- The four summary and warning services already load the employee, so they pass the same `User` along. That removes the second user lookup that happens today.

### 7. Employee without a ZEP username in the absent-employee run

Today, `GetEmployeeAbsencesService` throws when an active user has no ZEP username. That exception escapes the scheduler loop and stops the run for every user after that one.

After the change, the month-end service treats such a user as "not fully absent" and returns `Optional.empty()`. This is the only behaviour change (spec: "Employee without ZEP username is not treated as absent"). Other per-user failures still propagate as they do today.

### 8. Keep the rule that persistence classes stay private, and enforce it

Add an ArchUnit rule: a hexagon `*Entity` or `*PanacheRepository` may only be used by classes in its own package. This covers the spec scenario "Another aggregate's persistence model stays private". After `UserIdentityLookupAdapter` is deleted, the rule passes.

## Risks / Trade-offs

- **Logic moves can change behaviour without anyone noticing,** especially expected working days, qualifying absences and completed employees. → Move the existing adapter tests to the new domain services first, with the same cases and expectations, and only then delete the adapters.
- **Package cycles appear,** for example `user` → monthend domain (release dates) and monthend → `user`. → Accepted. Step two dissolves these packages, and no rule enforces direction between modules (non-goal).
- **Monthend domain models now hold the whole `Project`,** including dates the snapshot left out on purpose. → Activeness is still checked when the project is loaded. The dates aren't used further, and nothing is persisted from these models.
- **Many test classes change** (about 18 mocking the removed ports). → Do it per consumer, in small commits that each build green. Use Instancio and set only the fields that are asserted on.

## Migration Plan

A pure refactoring with no data or contract change. It ships in one deploy, and rollback is a git revert.

## Open Questions

None.
