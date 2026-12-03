# Design

## Context

See proposal.md for the motivation. Current state relevant to the approach:

- **`WorkerResourceImpl`**: every calculation runs in the REST class or in legacy services:
  - `ZepRestServiceImpl`
  - `MonthlyReportServiceImpl`
  - `WorkingTimeUtil`
  - `AbsenceServiceImpl`
  - `DateHelperServiceImpl`
  - `PersonioEmployeesServiceImpl`
- **Hexagon worktime already has:**
  - absences per day (`GetEmployeeAbsencesUseCase`, `WorkTimeAbsenceZepPort`)
  - detailed bookings with date, duration, billability and process (`WorkTimeBookingZepPort`)
  - expected working days from the user's regular working times, employment start and Austrian holidays (`WorkTimeExpectedWorkingDaysPort`, `OfficeCalendarUtil`)
- **Hexagon user BC** owns Personio. `PersonioEmployeeAdapter` uses the legacy `PersonioEmployeesClient`, but only reads the Personio id. `PersonioEmployeeDto` already carries guild lead, internal project lead and the credit-card attribute. The client also offers the absence balance call.
- **ZEP receipts:** there is a ZEP REST receipt client and service (`ZepReceiptRestClient`, `ReceiptService`). No hexagon code uses them yet.
- **Wiring for a new BC:** the OpenAPI generator produces one API interface per tag, so a new BC needs no build configuration change. ArchUnit rules are wildcard-based and need no change for a new BC either.
- **Existing cross-BC pattern:** worktime outbound adapters already read the user BC's `UserRepository` and domain model, e.g. `WorkTimeUserSnapshotAdapter` and `WorkTimeExpectedWorkingDaysAdapter`.

## Goals / Non-Goals

**Goals:**
- Exactly one endpoint per v2 dashboard widget, each returning everything that widget shows.
- All calculations are pure domain services that can be unit tested without ZEP or Personio.
- Personio stays behind the user BC. Worktime and expense express their needs as their own outbound ports.
- Remove the `/worker` path and every legacy class that only it uses.

**Non-Goals:**
- Changing how month-end or the warning calculators use absences. They keep ignoring the new approval flag.
- Unifying the two worktime ZEP attendance adapters.
- Half-day absences. ZEP's half-day marker is not mapped today and stays unmapped.
- Caching Personio or ZEP responses.

## Decisions

### D1: Placement by data ownership, one endpoint per widget

```
widget        endpoint                                  BC        own data                    from user BC
leaders       GET /users/me/leaders                     user      Personio profile            -
absences      GET /worktime/absence-summary/{payrollMonth}     worktime  ZEP absences + bookings  vacation balance
office days   GET /worktime/office-day-summary/{payrollMonth}  worktime  ZEP absences             expected working days
hours summary GET /worktime/hours-summary/{payrollMonth}       worktime  ZEP bookings + absences  expected working hours
bills         GET /expenses/receipt-summary/{payrollMonth}     expense   ZEP receipts             credit-card flag, ZEP username
```

- **Alternative: put everything in the user BC.** This was rejected. It turns user into "whatever the employee dashboard shows" and would need a second copy of the absence model.
- **Alternative: let the frontend combine smaller endpoints**, for example a separate overtime endpoint or a separate Personio profile endpoint. This was rejected in favour of one call per widget.
- **Relation to the work time report:** the hours summary is its own read model. The `worktime-report` rule "no precomputed totals" applies to the report and stays unchanged.
- **Naming:** every widget endpoint and capability is named `<subject>-summary` (`absence-summary`, `office-day-summary`, `hours-summary`, `receipt-summary`). "Attendance" is avoided because in worktime it already means a ZEP booking record. `/worktime/absences` stays free for a possible future list of the absences themselves.

### D2: New `expense` BC

```
expense/
  domain/model          Receipt (payment method, hasAttachment), PaymentMethod, ReceiptSummary
  domain/services       ReceiptSummaryCalculator
  domain/error          ExpenseException, ExpenseEmployeeNotFoundException
  application           GetReceiptSummaryService
  application/port/inbound   GetReceiptSummaryUseCase
  application/port/outbound  ExpenseReceiptZepPort, ExpenseEmployeeSnapshotPort, ExpenseCreditCardPort
  adapter/outbound      ExpenseReceiptZepAdapter (ReceiptService), ExpenseEmployeeSnapshotAdapter (UserRepository),
                        ExpenseCreditCardAdapter (user PersonioEmployeePort)
  adapter/inbound/rest  ExpenseResource implements ExpenseApi, ExpenseRestMapper,
                        ExpenseDomainExceptionMapper (not found -> 404), payroll-month parsing -> 400
```

- `ExpenseReceiptZepAdapter` filters the month's receipts by the employee's ZEP username. It decides whether each receipt has an attachment: no file name means no attachment; otherwise it asks ZEP for the attachment, and an empty response means no attachment. The domain receives a `Receipt` with `hasAttachment` already set, so ZEP's attachment mechanics stay in the adapter.
- Payment method `privat` maps to `PRIVATE`. Every other value maps to `COMPANY` (spec: receipts without the private method count as company paid).
- **Alternative: a receipt use case in worktime.** This was rejected because receipts are not work time.

### D3: Personio access through the user BC

- **User BC port:** `PersonioEmployeePort` (user `application/port/outbound`) gets two methods. `findProfileByEmail(Email)` returns `Optional<PersonioProfile>`. `findAvailableVacationDays(PersonioId)` returns `Optional<BigDecimal>`.
- **`PersonioProfile`:** the existing, so far unused record is reshaped to `(guildLead, internalProjectLead, hasCompanyCreditCard)`. The vacation balance comes from a separate Personio call and is only needed by one widget, so it gets its own method.
- **Vacation balance lookup:** it uses the Personio id stored on the user aggregate. No Personio id means unknown.
- **Leaders:** a new user use case `GetOwnLeadersUseCase` reads `findProfileByEmail` for the acting user.
- **Worktime side:** `WorkTimeVacationBalancePort`, with an adapter that loads the user and calls `findAvailableVacationDays`.
- **Expense side:** `ExpenseCreditCardPort`, with an adapter that calls `findProfileByEmail`.
- **Personio errors:** when Personio fails (exception or non-2xx), the adapters log a WARN and report "unknown" (`Optional.empty()`). The widget still renders the ZEP part. This matches the specs' "unknown" outcome, and legacy also degraded to a default.
- **Personio attribute mapping:**
  - The credit-card attribute (`dynamic_12159545`) is `Ja` for true and anything else for false. A missing attribute means false, not an NPE.
  - Lead attributes are converted from blank to `null`.
  - The paid-vacation balance entry is id `104066`.
  - `AbsenceBalanceResponse.availableBalance` changes from `Integer` to `BigDecimal` so fractional days survive. Its only other user is the legacy service, which is deleted.
- **Alternative: worktime and expense call `PersonioEmployeesClient` directly.** This was rejected. It would spread Personio knowledge (attribute ids, balance id) across three BCs.

### D4: Absence approval flag

- `Absence` becomes `(date, type, approved)`. `WorkTimeAbsenceZepAdapter` maps ZEP's `approved` (null means not approved). It keeps returning all absences, still as calendar days.
- Month-end and the warnings keep their current behaviour.
- The new summaries filter on `approved` and intersect the result with expected working days.
- **Alternative: filter in the adapter.** This was rejected because it would silently change month-end auto-completion.

### D5: Expected working hours per day

- **New port method:** `WorkTimeExpectedWorkingDaysPort` gains `Optional<Map<LocalDate, Duration>> expectedWorkingHours(UserId, YearMonth)`.
  - For every expected working day, the map holds the regular hours for that weekday from the regular working time valid on that day (`RegularWorkingTimes.active(LocalDate)`).
  - It is empty when no regular working time is known.
  - Fractional hours are kept, with minute precision as in the current adapter.
- **Existing method:** `expectedWorkingDays` stays as it is. Office days and absence summary keep using it, because they need days even when no hours are known; it then falls back to all calendar working days.
- **Alternative: compute target hours in the adapter.** This was rejected because the absence-dependent part is business logic and belongs in the domain.

### D6: Pure domain calculators, clock in the application service

- **New worktime domain services:**

  | service | inputs | returns |
  |---|---|---|
  | `AbsenceSummaryCalculator` | absences, expected days, bookings, vacation balance | `AbsenceSummary` |
  | `OfficeDaySummaryCalculator` | absences, expected days | `OfficeDaySummary` |
  | `HoursSummaryCalculator` | bookings, absences, expected hours, evaluation day | `HoursSummary` |

- **Application services** load data through ports, derive the evaluation day from the injected `Clock`, and call the calculators. The evaluation day is the month end for past months, today for the current month, and "before the month" for future months.
- **Absence types:** `AbsenceType` gets `reducesTargetHours()`. It is false for `HOME_OFFICE`, `CONFERENCE`, `EXTERNAL_TRAINING` and `COMPENSATORY_TIME_OFF`, and true for all others. This keeps the legacy semantics.
- **Doctor's visits:** `ProjectBooking` gets `isDoctorVisit()`, which compares its process with ZEP task `233`, the "Arztbesuch" task of the internal project. That is the same identification `DoctorAppointmentCalculator` uses. Task ids are unique in ZEP, so this implies the internal project.
- **Rounding:** `billablePercentage` uses `HALF_UP` with 2 decimals. Hours are not rounded.

### D7: Hours summary reads detailed bookings

- Total hours, billable hours and the worked side of overtime are summed from `WorkTimeBookingZepPort` bookings. These have a date (needed for "up to today") and a billable flag, and they include journeys.
- **Alternative: `WorkTimeZepPort` attendances.** These aggregate billable and non-billable hours per project but have no dates, so they cannot answer "up to the evaluation day".

### D8: Deliberate differences from the legacy endpoints

| Topic | Legacy | New |
|---|---|---|
| Regular hours | truncated to whole hours (7.5 becomes 7) | fractional kept |
| Absence crossing the month start (overtime) | dropped entirely | clipped to the month |
| Year in absence month filter (overtime) | ignored | respected |
| Future absences in the current month | reduced the target | ignored after the evaluation day |
| Weekend/holiday work in the current month | excluded from overtime | counted |
| Overlapping absences | counted twice (counts, overtime) | once per day |
| Office days: unapproved absences | counted as absent | ignored |
| Working-day basis | plain calendar | employee's expected working days (part-time weekdays, employment start) |
| Vacation balance | truncated to int, 0 on error | decimal, `null` when unknown |
| Leaders without Personio record | 500 | 200 with nulls |
| Bills without Personio record | 200 with empty body | 200 with counts, `hasCompanyCreditCard: null` |
| Billable % | unrounded | 2 decimals |

### D9: Legacy removal

- **Delete:**
  - `WorkerResource`, `WorkerResourceImpl` and the six DTOs (`MonthlyBillInfoDto`, `ProjectHoursSummaryDto`, `MonthlyAbsencesDto`, `MonthlyOfficeDaysDto`, `LeadersDto`, `AttendancesDto`) with their mappers
  - `MonthlyReportService(Impl)` and the `Attendances` domain model
  - `PersonioEmployeesService(Impl)`
  - the methods `getMonthlyBillInfoForEmployee`, `getAllProjectsForMonthAndEmployee`, `getDoctorsVisitingTimeForMonthAndEmployee` and `getBillableForEmployee` from `ZepService` and all its implementations, REST and SOAP
  - `getNumberOfFridaysInMonth`, `numberOfFridaysAbsent` and `getOvertimeForEmployee`, plus their legacy domain models and tests
- **Keep anything with another caller.** Each candidate is checked with a usage search before deletion, because some, such as `AbsenceService` (the legacy service) or `WorkingTimeUtil` helpers, may have other callers. The ZEP receipt client and service are kept and are now used by the expense adapter. The Personio client and DTOs are kept for the user BC.

### D10: API contract sketch

The OpenAPI contract is the source of truth for the API surface, so the specs no longer list response fields. This sketch shows the contract impact for review. It is not the exact YAML: schema names, `$ref` layout and file split are decided when the OpenAPI files are written (first task of each endpoint group in tasks.md), and the result is checked against this sketch.

All new endpoints use `bearerAuth`, require the EMPLOYEE role, take the actor from the token and accept no employee identifier. `401` and `403` follow the common responses. `null` always means "unknown" in the sense of the capability specs.

```
GET /users/me/leaders                                tag User       (user.yaml)
  200  Leaders
         internalProjectLead      string | null    not set or unknown to Personio
         guildLead                string | null    not set or unknown to Personio

GET /worktime/absence-summary/{payrollMonth}         tag WorkTime   (worktime.yaml)
  200  WorkTimeAbsenceSummary
         vacationDays             integer    \
         compensatoryDays         integer     |
         nursingDays              integer     |
         maternityLeaveDays       integer     |
         externalTrainingDays     integer     |  approved absence days per
         conferenceDays           integer     |  type on expected working
         maternityProtectionDays  integer     |  days (no home office)
         fatherMonthDays          integer     |
         paidSpecialLeaveDays     integer     |
         nonPaidVacationDays      integer     |
         paidSickLeaveDays        integer    /
         doctorsVisitHours        number
         availableVacationDays    number | null    unknown to Personio
  400  malformed payroll month
  404  employee not active in the month

GET /worktime/office-day-summary/{payrollMonth}      tag WorkTime   (worktime.yaml)
  200  WorkTimeOfficeDaySummary
         officeDays               integer
         homeOfficeDays           integer
         fridaysAtTheOffice       integer
  400  malformed payroll month
  404  employee not active in the month

GET /worktime/hours-summary/{payrollMonth}           tag WorkTime   (worktime.yaml)
  200  WorkTimeHoursSummary
         totalHours               number
         billableHours            number
         billablePercentage       number           2 decimals
         overtimeHours            number | null    no regular working times
  400  malformed payroll month
  404  employee not active in the month

GET /expenses/receipt-summary/{payrollMonth}         tag Expense    (new expense.yaml)
  200  ExpenseReceiptSummary
         totalReceipts            integer
         privateReceipts          integer
         companyReceipts          integer
         hasMissingAttachments    boolean
         hasCompanyCreditCard     boolean | null   unknown to Personio
  400  malformed payroll month
  404  employee not active in the month

REMOVED  GET /worker/bills, /worker/projects, /worker/absences,
         /worker/officedays, /worker/leaders, /worker/attendances
NEW TAG  Expense
```

- **Alternative: list the fields in the `*-rest-api` specs**, as the existing specs do. This was rejected because the fields would then exist in the specs and in the OpenAPI contract and drift apart. The design is archived with the change, so this sketch does not become a second living copy.

## Risks / Trade-offs

- **[A ZEP booking with an unknown activity or vehicle makes the booking mapping throw]** → The absence summary (doctor hours) and the hours summary then fail with 500, as the warnings endpoint already does. Accepted for consistency. A fix belongs in the booking mapping, not here.
- **[N+1 ZEP calls for receipt attachments]** → One call per receipt with a file name, which is the legacy behaviour. Employees have few receipts per month. The calls can run concurrently in the adapter if latency becomes visible.
- **[All receipts of the month are fetched and filtered locally]** → This is the legacy behaviour. If the ZEP receipts endpoint supports an employee filter, the adapter can use it without changing behaviour.
- **[Numbers shown to employees change because of D8]** → They change on purpose. The design records each difference, and the release notes for the v2 frontend should mention overtime and office days.
- **[The coordinated release breaks the dashboard if only one side ships]** → See the migration plan.
- **[Personio returns the balance in a format other than plain decimal]** → Covered by an adapter test using a real response sample.

## Migration Plan

1. Implement and merge the backend change. This includes removing `/worker/*`.
2. Release the v2 frontend switch, which replaces the worker API service with calls to the new endpoints, together with the backend release. The v2 dashboard is the only consumer.
3. **Rollback:** redeploy the previous backend and frontend versions together. No data migration is involved; all endpoints are read-only.

## Open Questions

- Does the ZEP `/receipts` endpoint accept an employee filter? This is an optimisation only (see Risks).
