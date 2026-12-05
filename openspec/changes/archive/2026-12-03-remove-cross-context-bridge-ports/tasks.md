# Tasks

Write tests following the `java-junit` skill and the AGENTS.md conventions (Instancio, setting only the fields under test). Each group ends with a green `mvn test` for the touched test classes.

## 1. Aggregate references and month-scoped repository reads

- [x] 1.1 Add `User.toRef()` and `Project.toRef()` (design decision 4); verify with unit tests in `UserTest`/`ProjectTest` that id, name/fullName, zepUsername and zepId are carried over
- [x] 1.2 Add `findActiveIn(YearMonth)` to `UserRepository` and `ProjectRepository`, implemented in the repository adapters as `findAll()` filtered by `isActiveIn` (design decision 2); verify with repository adapter tests: inactive user, system actor, project ended before the month, project starting after the month

## 2. Query use cases for inbound adapters

- [x] 2.1 Add `getActiveUsers(YearMonth)` to `GetActiveUsersUseCase` and make the no-argument method delegate to it with the previous payroll month; verify that the existing `GetActiveUsersServiceTest` passes unchanged, and add a test for an explicit month
- [x] 2.2 Add `GetUserReferencesUseCase` and its service, returning `UserRef`s for the given IDs that are active in the month or are the system actor; verify with a service test covering an inactive user (excluded), the system actor (included) and empty input
- [x] 2.3 Add `GetUserUseCase` and its service (`findById`); verify with a service test for a found and a missing user
- [x] 2.4 Add `GetProjectReferencesUseCase` and its service, returning `ProjectRef`s for the given IDs that are active in the month; verify with a service test covering an inactive project and empty input

## 3. Worktime: read users and projects directly

- [x] 3.1 Change `ActiveEmployeeResolver` to load the `User` via `UserRepository.findById` filtered by `isActiveIn`, keeping the not-found and missing-ZEP-username errors; verify with the existing resolver and service tests, switched from snapshot-port mocks to `UserRepository` mocks
- [x] 3.2 Switch `GetEmployeeAbsencesService`, `GetEmployeeHoursSummaryService`, `GetEmployeeOfficeDaySummaryService`, `GetEmployeeAbsenceSummaryService`, `GetEmployeeWarningsService` and `GetWorkTimeReportService` (including `WorkTimeScope`) from `WorkTimeUserSnapshotPort` and `WorkTimeProjectSnapshotPort` to `UserRepository` and `ProjectRepository`, building `UserRef`/`ProjectRef` via `toRef()`; verify that the service tests pass with repository mocks and the same expectations
- [x] 3.3 Replace `WorkTimeVacationBalancePort` with a direct call from `GetEmployeeAbsenceSummaryService` to `PersonioEmployeePort.findAvailableVacationDays` when `personioId` is present; move the `WorkTimeVacationBalanceAdapterTest` cases into `GetEmployeeAbsenceSummaryServiceTest` (with and without Personio ID) and verify they pass
- [x] 3.4 Delete `WorkTimeUserSnapshotPort`, `WorkTimeProjectSnapshotPort`, `WorkTimeVacationBalancePort`, their adapters and mappers, and `WorkTimeUserSnapshotAdapterTest`/`WorkTimeProjectSnapshotAdapterTest`/`WorkTimeVacationBalanceAdapterTest`; verify that `mvn test` compiles and passes

## 4. Worktime: split expected working days

- [x] 4.1 Add the `ExpectedWorkingTime` worktime domain service with `expectedWorkingDays(User, RegularWorkingTimes, YearMonth)` and `expectedWorkingHours(User, RegularWorkingTimes, YearMonth)`, moving the calculation over unchanged from `WorkTimeExpectedWorkingDaysAdapter`; verify by moving every `WorkTimeExpectedWorkingDaysAdapterTest` case (including the per-day schedule cases from #839) into `ExpectedWorkingTimeTest`, all passing with unchanged expectations
- [x] 4.2 Add `WorkTimeRegularWorkingTimesZepPort` and its adapter wrapping the legacy `RegularWorkingTimesService`, with a MapStruct mapper (plus a `default` helper for converting hours to `Duration`) for `ZepRegularWorkingTimes` → `RegularWorkingTime`; verify with an adapter or mapper test covering null start date, null hours and fractional hours
- [x] 4.3 Switch the four consumers of `WorkTimeExpectedWorkingDaysPort` to the ZEP port plus `ExpectedWorkingTime`, reusing the `User` they already loaded, then delete the old port, adapter and adapter test; verify that the summary and warning service tests pass

## 5. Monthend: read users and projects directly

- [x] 5.1 Replace `MonthEndProjectSnapshot` with `Project` in `MonthEndProjectContext`, `MonthEndEmployeeProjectContext` and `MonthEndTaskPlanningService` (`leadIds` → `leads`); verify that `MonthEndTaskPlanningServiceTest` passes with `Project` fixtures
- [x] 5.2 Switch `GenerateMonthEndTasksService`, `PrematureMonthEndPreparationService`, `MonthEndProjectContextService`, `MonthEndEmployeeProjectContextService` and `CreateClarificationFromZepMailService` from the month-end snapshot ports to `UserRepository.findActiveIn`/`ProjectRepository.findActiveIn`, and to `findById`/`findAllByIds` filtered by `isActiveIn`; verify that their service tests pass with repository mocks, including the inactive-lead and system-actor exclusion cases
- [x] 5.3 Switch `MonthEndResource` reference resolution to `GetUserReferencesUseCase` and `GetProjectReferencesUseCase`; verify that `MonthEndResourceTest` passes, including the "MEGA System" display case for the system actor
- [x] 5.4 Switch `AbsentEmployeeMonthEndScheduler` to `GetActiveUsersUseCase.getActiveUsers(month)`; verify that `AbsentEmployeeMonthEndSchedulerTest` passes
- [x] 5.5 Delete `MonthEndUserSnapshotPort`, `MonthEndProjectSnapshotPort`, `MonthEndProjectSnapshot`, `UserSnapshotAdapter`, `ProjectSnapshotAdapter`, both snapshot mappers and `UserSnapshotAdapterTest`; verify that `mvn test` compiles and passes

## 6. Monthend: absences and release-date completion

- [x] 6.1 Add the monthend domain service `FullMonthAbsencePolicy` (qualifying absence types, plus every working day covered); verify by moving the `MonthEndWorkTimeAbsenceAdapterTest` cases (home office and external training excluded, vacation included, duplicate days) and the existing "absent every working day" cases into its unit test
- [x] 6.2 Change `CompleteTasksForAbsentEmployeeService` to load the user via `UserRepository`, return `Optional.empty()` for an unknown user or one without a ZEP username, fetch absences via `WorkTimeAbsenceZepPort` and decide via `FullMonthAbsencePolicy`; then delete `MonthEndEmployeeAbsencePort`, `MonthEndWorkTimeAbsenceAdapter` and its test. Verify that `CompleteTasksForAbsentEmployeeServiceTest` passes and covers the no-ZEP-username case (spec: "Employee without ZEP username is not treated as absent")
- [x] 6.3 Add a monthend domain method or service that returns the employees whose month-end tasks are all DONE; switch `AutoUpdateReleaseDatesService` to `MonthEndTaskRepository.findByMonth` plus that method, then delete `PayrollMonthCompletionPort`, `PayrollMonthCompletionAdapter` and its test. Verify by moving the adapter test cases into the domain test, and verify that `AutoUpdateReleaseDatesServiceTest` passes

## 7. Expense, project lead sync and notification

- [x] 7.1 Switch `GetReceiptSummaryService` from `ExpenseEmployeeSnapshotPort` to `UserRepository.findById` filtered by `isActiveIn`, and from `ExpenseCreditCardPort` to `PersonioEmployeePort.findProfileByEmail` plus a new `CreditCardStatus.of(Optional<PersonioProfile>)`; delete the ports, adapters, mapper, `ExpenseEmployee` and the adapter tests. Verify with a `CreditCardStatus` unit test (HAS_CARD/NO_CARD/UNKNOWN), and verify that `GetReceiptSummaryServiceTest` passes, including the inactive-employee not-found case
- [x] 7.2 Switch `SyncProjectLeadsService` from `UserIdentityLookupPort` to `UserRepository.findByZepUsername(...).map(User::id)`, then delete the port, `UserIdentityLookupAdapter` and its test; verify that `SyncProjectLeadsServiceTest` passes, including the unknown-username skip case
- [x] 7.3 Switch `ClarificationLifecycleNotificationAdapter` from `UserRepository` to `GetUserUseCase`; verify that its test passes

## 8. Architecture guard rail and leftover check

- [x] 8.1 Add an ArchUnit rule to `HexagonalArchitectureTest`: hexagon `*Entity` and `*PanacheRepository` classes are only used from their own package (design decision 8); verify with `mvn test -Dtest=HexagonalArchitectureTest`
- [x] 8.2 Check that no removed type remains: `grep -rE "SnapshotPort|SnapshotAdapter|SnapshotMapper|MonthEndProjectSnapshot|ExpenseEmployee\b|UserIdentityLookup|ExpectedWorkingDaysPort|VacationBalancePort|MonthEndEmployeeAbsencePort|PayrollMonthCompletion|ExpenseCreditCardPort" src/` returns no matches

## 9. Code hygiene

- [x] 9.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes
