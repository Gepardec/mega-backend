# Month-End Absent Employee Auto-Completion

## Purpose

Defines the use case and scheduler that automatically complete open month-end tasks for employees who were absent for an entire calendar month, and specifies the outbound port through which the `monthend` BC retrieves qualifying absence data from the `worktime` BC.

## Requirements

### Requirement: Open monthend tasks are auto-completed for employees absent an entire month
The system SHALL provide `CompleteTasksForAbsentEmployeeUseCase` in the `monthend` BC. When called for a given `UserId` and `YearMonth`, the use case SHALL:
1. Determine the employee's qualifying absent days from ZEP (see "Only qualifying absences count towards a fully absent month")
2. Check whether every working day of the month (per `OfficeCalendarUtil.isWorkingDay`) is covered by a qualifying absence
3. If not fully absent: return `Optional.empty()` without modifying any state
4. If fully absent: complete all open subject tasks via `task.completeBySystem()` and create one `MonthEndClarification` per distinct `projectId` via `MonthEndClarification.createBySystem()` with `SystemActor.USER_ID` as creator and the text "Aufgrund von Abwesenheiten wurde der Monat automatisch bestätigt."
5. Return `Optional.of(new AbsentEmployeeAutoCompletion(employeeId, month))`

#### Scenario: Fully absent employee has their open tasks completed
- **WHEN** `CompleteTasksForAbsentEmployeeUseCase.complete(employeeId, month)` is called and the employee was absent every working day
- **THEN** all open `MonthEndTask` records where `subjectEmployeeId` equals that employee are set to `DONE`
- **THEN** `completedBy` on each task is `SystemActor.USER_ID`
- **THEN** the use case returns a present `Optional<AbsentEmployeeAutoCompletion>`

#### Scenario: One clarification is created per distinct project
- **WHEN** the absent employee had open tasks across two distinct projects
- **THEN** exactly two `MonthEndClarification` records are created, one per project
- **THEN** each clarification has `createdBy` equal to `SystemActor.USER_ID`
- **THEN** the clarification text is "Aufgrund von Abwesenheiten wurde der Monat automatisch bestätigt."

#### Scenario: Non-absent employee is skipped
- **WHEN** `CompleteTasksForAbsentEmployeeUseCase.complete(employeeId, month)` is called and the employee was present on at least one working day
- **THEN** no tasks are modified
- **THEN** no clarifications are created
- **THEN** the use case returns `Optional.empty()`

#### Scenario: Already-done tasks are not re-completed
- **WHEN** the use case is called for a fully absent employee whose tasks are already `DONE`
- **THEN** no tasks change state
- **THEN** the use case returns `Optional.empty()`

#### Scenario: No open tasks results in no clarifications and no completion
- **WHEN** the use case is called for a fully absent employee who has no open subject tasks
- **THEN** no clarifications are created
- **THEN** the use case returns `Optional.empty()`

### Requirement: The absent-employee auto-completion runs as a scheduled job on the last working day of the month at end of business
The system SHALL provide `AbsentEmployeeMonthEndScheduler` in `monthend/adapter/inbound`. It SHALL run at **17:00 on the last day of each month** (cron day-of-month `L`), with no additional working-day guard. When triggered, it SHALL call `CompleteTasksForAbsentEmployeeUseCase` once per user active in the current month. Each auto-completion result SHALL be logged at `INFO` level.

#### Scenario: Scheduler fans out over all active users on the last working day
- **WHEN** the scheduler fires on the last working day of a month
- **THEN** `CompleteTasksForAbsentEmployeeUseCase.complete` is called once per active user
- **THEN** auto-completions are logged at INFO level

#### Scenario: Scheduler skips execution on non-last working days
- **WHEN** the scheduler fires on a day that is not the last working day of the month
- **THEN** no use case calls are made

### Requirement: Only qualifying absences count towards a fully absent month
Month-end SHALL decide whether an employee was absent for an entire month from the employee's ZEP absences in that month. Only absences approved in ZEP SHALL count. Home office and external training SHALL NOT count as absences for this decision; every other absence type SHALL count.

#### Scenario: Home office does not count as absence
- **WHEN** the absent-employee auto-completion runs for an employee whose only ZEP absences in the month are home office days covering every working day
- **THEN** the employee's open month-end tasks remain open
- **THEN** no clarification is created for the employee

#### Scenario: Vacation counts as absence
- **WHEN** the absent-employee auto-completion runs for an employee on approved vacation on every working day of the month
- **THEN** the employee's open month-end tasks are completed by the system

#### Scenario: Unapproved absence does not count
- **WHEN** the absent-employee auto-completion runs for an employee whose vacation covers every working day of the month but is not approved in ZEP
- **THEN** the employee's open month-end tasks remain open
- **THEN** no clarification is created for the employee

#### Scenario: One unapproved day prevents auto-completion
- **WHEN** the absent-employee auto-completion runs for an employee with approved absences on every working day except one, where the absence is not approved in ZEP
- **THEN** the employee's open month-end tasks remain open

#### Scenario: Employee without ZEP username is not treated as absent
- **WHEN** the absent-employee auto-completion runs for an active user who has no ZEP username
- **THEN** the user's open month-end tasks remain open
- **THEN** the run continues for the remaining users
