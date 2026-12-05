## MODIFIED Requirements

### Requirement: Open monthend tasks are auto-completed for employees absent an entire month
The system SHALL provide `CompleteTasksForAbsentEmployeeUseCase` in `monthend`. When called for a given `UserId` and `YearMonth`, the use case SHALL:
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
