# Proposal

## Why

Absences travel through the domain as a bare `List<Absence>`, so every consumer rebuilds the same filtering with its own stream chain ("approved", "on an expected working day", "of type X", "reduces target hours", "dates of"). "Approved absences on expected working days" is a real domain concept with no name in the code. It is copied in three calculators. Two other consumers leave out the approval check:
- **Month-end full-absence rule:** an unapproved vacation request covering a whole month currently auto-completes that employee's month-end tasks.
- **No-time-entry warning:** an unapproved absence currently excuses a day without bookings.

## What Changes

- Introduce a first-class collection value object for absences in the worktime domain, following the existing `WorkTimeBookings`, `WorkTimeWarnings` and `WarningRuleSettings` pattern. It names the recurring operations: approved only, on given days, of a type, reducing target hours, dates, dates by type.
- The ZEP absence port returns the new collection instead of `List<Absence>`.
- Remove the employee-absences use case and its service. Nothing calls it, and no REST endpoint exposes it.
- The office-day, absence and hours summary calculators keep their role as domain services, because each combines absences with other inputs. Their absence filtering moves onto the collection. Behaviour is unchanged.
- **Behaviour change:** month-end counts only **approved** absences when deciding whether an employee was absent for an entire month. Unapproved absences no longer trigger auto-completion.
- **Behaviour change:** only **approved** non-home-office absences excuse a missing time entry. A day covered only by an unapproved absence gets a `NO_TIME_ENTRY` warning.
- No REST, persistence or scheduling changes.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `monthend-absent-employee-auto-completion`: only approved absences count towards a fully absent month.
- `worktime-warning-no-time-entry`: only approved absences excuse a missing time entry.
- `worktime-absences`: absences are no longer offered as a query of their own. The requirement now describes the absence data the worktime BC reads from ZEP, without the unknown-employee rejection that only the removed query had.

## Impact

- **New:** absence collection value object in `worktime/domain/model`, with unit tests.
- **Removed:** `GetEmployeeAbsencesUseCase`, `GetEmployeeAbsencesService` and `GetEmployeeAbsencesServiceTest`.
- **Changed:**
  - `OfficeDaySummaryCalculator`, `AbsenceSummaryCalculator`, `HoursSummaryCalculator` and `FullMonthAbsencePolicy` use the collection.
  - `FullMonthAbsencePolicy` and the excused-dates derivation in `GetEmployeeWarningsService` add the approval filter.
  - `WorkTimeAbsenceZepPort` and its adapter return the collection.
  - The summary services, `GetEmployeeWarningsService` and `CompleteTasksForAbsentEmployeeService` follow the new signatures.
- **Tests:** the calculator, policy and service tests switch to the collection. New tests cover the approval rule in month-end and in the no-time-entry warning.
- **Unchanged:** OpenAPI contract, database schema, the summary endpoints' results.
