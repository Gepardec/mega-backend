## MODIFIED Requirements

### Requirement: The absent-employee auto-completion runs as a scheduled job on the last working day of the month at end of business
The system SHALL provide `AbsentEmployeeMonthEndScheduler` as a month-end inbound adapter. It SHALL run at **17:00 on the last day of each month** (cron day-of-month `L`), with no additional working-day guard. When triggered, it SHALL call `CompleteTasksForAbsentEmployeeUseCase` once per user active in the current month. Each auto-completion result SHALL be logged at `INFO` level.

#### Scenario: Scheduler fans out over all active users on the last working day
- **WHEN** the scheduler fires on the last working day of a month
- **THEN** `CompleteTasksForAbsentEmployeeUseCase.complete` is called once per active user
- **THEN** auto-completions are logged at INFO level

#### Scenario: Scheduler skips execution on non-last working days
- **WHEN** the scheduler fires on a day that is not the last working day of the month
- **THEN** no use case calls are made
