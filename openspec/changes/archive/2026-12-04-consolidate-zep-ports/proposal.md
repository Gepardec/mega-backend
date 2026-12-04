# Proposal

## Why

All ZEP adapters now live in `shared/adapter/outbound/zep`, and side by side the ports show their history:

- **Two paths fetch the same ZEP attendances.** The work time report uses one path and computes hours from ZEP's `duration` field. Summaries and warnings use the other and compute hours from start/end time. The 24:00 → 00:00 fix exists only in the second path, so ZEP quirks can be fixed in one place and missed in the other.
- **The same "who is assigned to this project in this month" query exists twice**, once for worktime and once for month-end.
- **Ports are named after the topic that first needed them** (`WorkTime…ZepPort`, `MonthEndProjectAssignmentPort`, `ExpenseReceiptZepPort`), even though other topics now use them.
- **Employees are identified inconsistently:** `String zepEmployeeId`, `String zepUsername` or `ZepUsername`.

This change gives each ZEP capability one port and one adapter, named after what ZEP provides.

## What Changes

- **One attendance path.** The work time report reads the same bookings as the summaries and warnings. Its billable and non-billable hours are computed from each booking's start and end time, including the 24:00 fix, instead of ZEP's `duration` field. The report-only attendance model and its port and adapter are removed.
- **One project-membership query.** "Usernames assigned to a project in a month" becomes a method of the existing ZEP project port. The worktime and month-end variants and the separate membership adapter are removed.
- **Ports named by ZEP capability**, declared by the topic whose domain types they return:

  | Port | Topic |
  |---|---|
  | `ZepAttendancePort`, `ZepAbsencePort`, `ZepMealEntryPort`, `ZepProjectTaskPort` | worktime |
  | `ZepRegularWorkingTimesPort` | user (moved from worktime, because `RegularWorkingTimes` is a user type) |
  | `ZepReceiptPort` | expense |
  | `ZepProjectPort`, `ZepEmployeePort` | unchanged |

  Adapters and mappers in `shared/adapter/outbound/zep` are renamed to match.
- **`ZepUsername` replaces the plain-string employee identifiers** in every ZEP port signature.
- **Out of scope:** the adapters keep calling the legacy `com.gepardec.mega.zep.rest.service` classes. Absorbing those is a separate change.
- **Observable change:** work time report hours can differ from today's wherever ZEP's `duration` field doesn't equal end minus start. One known case: a booking ending at 24:00 now counts until midnight in the report too, as it already does in the summaries.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `worktime-report`: billable and non-billable hours are computed from booking start and end times, the same way as in every other worktime view.

## Impact

- **Code:**
  - The ZEP ports in worktime, expense, user and project are renamed, merged or moved, and their adapters in `shared/adapter/outbound/zep` are renamed to match.
  - In the domain, `WorkTimeAttendance` is removed. `WorkTimeEntry` and `WorkTimeReport` are built from bookings instead.
  - Affected consumers: `GetWorkTimeReportService`, the three month-end services that check project assignments, and the services using the renamed ports.
- **Tests:**
  - `WorkTimeZepAdapterTest` is deleted; its cases go to the attendance and project adapter tests.
  - `WorkTimeEntryTest`, `WorkTimeReportTest` and `GetWorkTimeReportServiceTest` are rewritten with bookings.
  - The renamed adapter tests are renamed with their adapters.
- **API:** the REST contract doesn't change. The `/worktime` report values can change in the edge cases above.
- **Unchanged:** legacy ZEP services, the Personio and mail ports, persistence.
