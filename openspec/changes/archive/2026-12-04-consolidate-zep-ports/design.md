# Design

## Context

See proposal.md for the motivation. The current state, all in `shared/adapter/outbound/zep` unless noted:

- **Two attendance paths over the same legacy call.**
  - `WorkTimeZepAdapter.fetchAttendancesForEmployee` calls `AttendanceService.getAttendanceForUserAndMonthAsync`. It drops attendances without an employee or project ID and maps each one to `WorkTimeAttendance(employeeZepId, projectZepId, billableHours, nonBillableHours)` using ZEP's `duration`.
  - `WorkTimeBookingZepAdapter.fetchBookingsForEmployee` calls `getAttendanceForUserAndMonth`, the same call awaited synchronously. `WorkTimeBookingZepMapper` maps it to `WorkTimeBooking` (project or journey) with `from`/`to`, including the 24:00 → 00:00 fix.
  - Despite its name, the `zepEmployeeId` of the first path is the ZEP username.
- **Two membership queries over the same legacy call.**
  - `WorkTimeZepAdapter.fetchProjectMembershipForMonth` → `Uni<List<String>>` (async, de-duplicated, without nulls). It is used by `GetWorkTimeReportService` to fan out over a lead's projects.
  - `ProjectMembershipAdapter.findAssignedUsernames` → `Set<String>` (sync). It is used by `GenerateMonthEndTasksService`, `PrematureMonthEndPreparationService` and `MonthEndEmployeeProjectContextService`.
  - Both end in `ProjectService.getProjectEmployeesForId[Async](zepId, month)`. `ZepProjectAdapter.fetchLeadUsernames` uses the same call with `month = null`.
- **Report domain.** `WorkTimeReport.assemble(month, Map<UserRef, List<WorkTimeAttendance>>, projectsByZepId)` groups by `projectZepId`. Each employee's month total is the sum over all their attendances, including attendances on unresolved projects. `WorkTimeEntry.of(...)` sums billable and non-billable hours.
- **Other ZEP ports, to be renamed:** `WorkTimeAbsenceZepPort`, `WorkTimeMealEntryZepPort`, `WorkTimeProjectTaskZepPort`, `WorkTimeRegularWorkingTimesZepPort` (it returns the user type `RegularWorkingTimes`), and `ExpenseReceiptZepPort`. `ZepProjectPort`, `ZepEmployeePort` and `ZepMailboxPort` already have capability names.

## Goals / Non-Goals

**Goals:**

- Exactly one port and one adapter per ZEP capability, named after the capability.
- Every port is declared by the topic whose domain types it returns.
- One mapping from a ZEP attendance to the domain, so a ZEP quirk is fixed once for every feature.
- `ZepUsername` in every ZEP port signature that identifies an employee.

**Non-Goals:**

- Absorbing or changing the legacy `com.gepardec.mega.zep.rest.service` classes.
- Changing `ZepEmployeePort` (its `Uni<Void>` writes stay) or the Personio and mail ports.
- Changing summaries, warnings or month-end behaviour.

## Decisions

### 1. Port map

| Before | After | Topic | Adapter (in `shared/adapter/outbound/zep`) |
|---|---|---|---|
| `WorkTimeBookingZepPort.fetchBookingsForEmployee(String, YearMonth)` and `WorkTimeZepPort.fetchAttendancesForEmployee(String, YearMonth)` | `ZepAttendancePort`: `fetchBookings(ZepUsername, YearMonth)` → `WorkTimeBookings` and `fetchBookingsAsync(ZepUsername, YearMonth)` → `Uni<WorkTimeBookings>` | worktime | `ZepAttendanceAdapter` + `ZepAttendanceMapper` (was `WorkTimeBookingZepAdapter`/`Mapper`) |
| `WorkTimeZepPort.fetchProjectMembershipForMonth` and `MonthEndProjectAssignmentPort.findAssignedUsernames` | `ZepProjectPort`: `fetchMemberUsernames(int zepId, YearMonth)` → `Set<ZepUsername>` and `fetchMemberUsernamesAsync(...)` → `Uni<Set<ZepUsername>>` | project | merged into `ZepProjectAdapter` |
| `WorkTimeAbsenceZepPort` | `ZepAbsencePort` | worktime | `ZepAbsenceAdapter` |
| `WorkTimeMealEntryZepPort` | `ZepMealEntryPort` | worktime | `ZepMealEntryAdapter` |
| `WorkTimeProjectTaskZepPort` | `ZepProjectTaskPort` | worktime | `ZepProjectTaskAdapter` + `ZepProjectTaskMapper` |
| `WorkTimeRegularWorkingTimesZepPort` (worktime) | `ZepRegularWorkingTimesPort` | **user** | `ZepRegularWorkingTimesAdapter` + `ZepRegularWorkingTimesMapper` |
| `ExpenseReceiptZepPort` | `ZepReceiptPort` | expense | `ZepReceiptAdapter` |

Removed: `WorkTimeZepPort`, `WorkTimeZepAdapter`, `MonthEndProjectAssignmentPort`, `ProjectMembershipAdapter` and `WorkTimeAttendance`.

Method names inside the renamed ports stay as they are, except where the parameter type changes to `ZepUsername`.

*Alternative:* put the membership query on a new `ZepProjectMembershipPort` in monthend. Rejected: membership is a question about a ZEP project, and `ZepProjectPort` already answers the closely related lead query.

### 2. Sync and async: two methods where a caller fans out

A port method returns `Uni` only where a caller fans out over many employees or projects. That applies to the report's attendances and memberships. Single-employee callers keep plain synchronous signatures, so the summaries and month-end code don't need Mutiny.

The adapter implements both methods over the same legacy call (`…Async` plus `.await().indefinitely()`, as the legacy service already does), so the mapping exists once.

*Alternative:* `Uni` only, with every sync caller awaiting. Rejected, because it spreads Mutiny into callers that don't need it. Sync only plus fan-out by other means: rejected, because it would change the report's concurrency model in a change that is about ports.

### 3. The report is built from bookings

- `WorkTimeReport.assemble(YearMonth, Map<UserRef, WorkTimeBookings>, Map<Integer, ProjectRef>)`.
- `WorkTimeEntry.of(UserRef, ProjectRef, List<WorkTimeBooking>, double employeeMonthTotalHours)` sums `durationInHours()` split by `billable()`.
- Bookings without a `projectZepId` are left out, as before. The month total is the sum over the remaining bookings, including bookings on unresolved projects (as today), and journey bookings count.
- `GetWorkTimeReportService` keeps its `Multi`/`Uni` fan-out and calls `fetchBookingsAsync(ZepUsername, month)`, keyed by `ZepUsername`.
- `WorkTimeScope.employeesByZepUsername` becomes `Map<ZepUsername, UserRef>`.

The values change only where ZEP's `duration` differs from end minus start. The known case is the 24:00 fix (spec: "Work time report hours come from booking start and end times").

### 4. `ZepUsername` in signatures

- The membership query returns `Set<ZepUsername>`. Its consumers (`GenerateMonthEndTasksService`, `PrematureMonthEndPreparationService`, `MonthEndEmployeeProjectContextService`, `GetWorkTimeReportService`) compare against `User.zepUsername()` / `UserRef.zepUsername()` directly, which removes their `.value()` string comparisons.
- Adapters convert at the boundary with `ZepUsername.of(...)`. Null and blank usernames are dropped there, which matches today's `filter(Objects::nonNull)`.

### 5. How to do the renames

Do port and adapter renames with IntelliJ "Rename" (`mcp__idea__rename_refactoring`) so that usages, tests and MapStruct references follow. Move `ZepRegularWorkingTimesPort` into `user/application/port/outbound`. Rename each test class with its adapter (the ArchUnit test-location rule applies). The class-level renames don't change behaviour.

## Risks / Trade-offs

- **Report values change where ZEP's `duration` ≠ end − start.** → Before switching (tasks 2.1/2.2), compare both sums for a few real employees and months on the ZEP test instance. If differences appear beyond the 24:00 case, record them in this design and decide before merging.
  *Comparison on the ZEP test instance (2026-12-04):* seven employees, 2026-01 to 2026-12, 336 bookings in total (2 to 115 per employee). ZEP `duration` and end − start were equal for every employee (diff 0 in each case). No 24:00 booking occurred in the sample, so that case is covered by the adapter and entry unit tests only. Test-instance data is small, so this is supporting evidence, not proof for production data.
- **Performance.** Bookings carry more fields than attendances, but they come from the same ZEP response, so there are no extra calls. → None needed.
- **`ZepProjectPort` gains two methods,** making it a slightly broader port. → Accepted: all its methods are ZEP project queries.
- **Many renames in one change.** → Do the renames and the merges in separate commits (tasks group 1 vs groups 2–3), so the logic changes stay reviewable.

## Migration Plan

Code only. No data or contract change. The report values may change in edge cases (see the spec). Rollback is a git revert.

## Open Questions

None. The comparison on the test instance is a verification step, not an open design decision.
