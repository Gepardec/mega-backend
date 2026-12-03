# Design

## Context

Absences are read from ZEP once per request, one `Absence(date, type, approved)` per day, and passed as `List<Absence>` to five consumers:

```
WorkTimeAbsenceZepPort --> List<Absence>
   |
   +--> OfficeDaySummaryCalculator   approved, on expected days, dates / HOME_OFFICE dates
   +--> AbsenceSummaryCalculator     approved, on expected days, dates by type
   +--> HoursSummaryCalculator       approved, reducing target hours, dates
   +--> GetEmployeeWarningsService   not HOME_OFFICE, dates -> excusedDates (no approval filter)
   +--> FullMonthAbsencePolicy       not HOME_OFFICE / EXT_TRAINING, dates (no approval filter)
```

The worktime domain already wraps other collections as records with behaviour: `WorkTimeBookings`, `WorkTimeWarnings`, `WarningRuleSettings`. Month-end uses the worktime `Absence` model and ZEP port directly, as decided in `remove-cross-context-bridge-ports`.

## Goals / Non-Goals

**Goals:**
- Name the recurring absence operations once, on a value object, so that consumers read like their rules.
- Make the approval decision visible at every call site.
- Move the rule for which absences excuse a missing time entry out of the application service and into the warning calculator that applies it.

**Non-Goals:**
- Turning `Absence` or the collection into an entity. Absences have no identity or lifecycle in this system.
- Replacing the summary calculators with factory methods on the result records.
- Modelling expected working days (`Set<LocalDate>`) as its own value object.

## Decisions

### 1. `Absences` is a record in the worktime domain model

`record Absences(List<Absence> values) implements Iterable<Absence>`, placed in `worktime/domain/model` next to `Absence`. It follows `WorkTimeBookings`:
- The compact constructor rejects a null list and null elements, and stores an immutable copy.
- `Iterable` lets existing for-each loops and tests stay readable.

Operations, each returning a new `Absences` or a plain JDK value:

| Operation | Returns | Used by |
|---|---|---|
| `approved()` | `Absences` | office-day, absence, hours, full-month |
| `on(Set<LocalDate> days)` | `Absences` | office-day, absence |
| `ofType(AbsenceType)` | `Absences` | office-day |
| `excluding(Set<AbsenceType>)`, `excluding(AbsenceType...)` | `Absences` | full-month, no-time-entry warning |
| `reducingTargetHours()` | `Absences` | hours |
| `dates()` | `Set<LocalDate>` | all |
| `datesByType()` | `Map<AbsenceType, Set<LocalDate>>` | absence summary |

Names state the domain meaning (`reducingTargetHours`), not the stream mechanics. There is no general `filter(Predicate)`, because that would bring back the unnamed chains.

**Alternative: keep `List<Absence>` and add static helpers.** Rejected. The helpers would be one more set of functions to discover. The type carries no guarantee and doesn't follow the existing pattern.

**Alternative: an entity or aggregate for an employee's absences in a month.** Rejected. Nothing is changed or protected here. The data is a read-only snapshot from ZEP.

### 2. The ZEP port returns `Absences`, and the unused use case goes

`WorkTimeAbsenceZepPort.fetchAbsencesForEmployee` returns `Absences`. The ZEP adapter wraps its result once. Callers never build the collection themselves, so the domain type sits at the boundary where absences enter the domain.

`GetEmployeeAbsencesUseCase` and its service are removed. No inbound adapter calls them, and the OpenAPI contract has no absences endpoint. Its "unknown employee" check isn't lost: every remaining consumer resolves the employee itself before reading absences.

**Alternative: wrap the list at each consumer.** Rejected. That repeats the wrapping in five places and lets a raw list leak in again.

### 3. Calculators stay domain services and get simpler

Each calculator combines absences with other inputs: expected working days, bookings, the vacation balance, expected hours, the evaluation day. None of these belongs to a single input, so a stateless domain service remains the right shape. The calculators take `Absences` instead of `Collection<Absence>`, and their absence logic becomes one chain:

```
relevant   = absences.approved().on(expectedWorkingDays)
officeDays = expectedWorkingDays minus relevant.dates()
homeOffice = relevant.ofType(HOME_OFFICE).dates()
```

Rule of thumb for later additions: an operation that only needs absences goes on `Absences`, and an operation that combines several concepts goes into a domain service.

**Alternative: factories like `OfficeDaySummary.from(absences, expectedDays)`.** Rejected. This is a matter of taste, and it makes the result records depend on their inputs. The REST mappers would then see these dependencies as well.

### 4. Month-end applies the approval filter in its own policy

`FullMonthAbsencePolicy.qualifyingAbsentDays` becomes `absences.approved().excluding(NON_QUALIFYING_ABSENCE_TYPES).dates()`. The rule belongs to month-end, so the filter stays in the month-end policy rather than in the port or adapter. The port keeps returning unapproved absences, as `worktime-absences` requires.

### 5. The warning evaluation carries `Absences`, and the no-time-entry calculator decides what excuses a day

Today `GetEmployeeWarningsService` turns absences into `excusedDates` (all absences except home office) and passes that set into `WorkTimeEvaluation`. That rule lives in the application layer, away from the calculator and spec that own it. `WorkTimeEvaluation` replaces `excusedDates` with `absences: Absences`. `NoEntryWarningCalculator` derives the excused days as `absences.approved().excluding(HOME_OFFICE).dates()`. The service only fetches and passes the data on.

Other warning calculators can later read absences from the evaluation without a new derived field per rule.

**Alternative: add the approval filter in the service and keep `excusedDates`.** Rejected. It fixes the behaviour but leaves a domain rule in the application layer, and it is the same amount of work.

## Risks / Trade-offs

- [An employee whose whole-month absence is still pending in ZEP when the scheduler runs on the last day of the month is no longer auto-completed] → This is the intended behaviour: they complete the month-end tasks themselves, or an approver approves before the job runs. The spec delta makes this explicit.
- [Days covered only by an unapproved absence now show a `NO_TIME_ENTRY` warning, which employees haven't seen before for pending requests] → This is intended. The warning goes away once the absence is approved in ZEP.
- [Test churn: about 15 test classes build `List<Absence>` and must wrap it] → This is a mechanical change. Instancio can build `Absences` directly.
- [The collection may grow into a catch-all] → It only gets operations that need nothing but absences (decision 3).
