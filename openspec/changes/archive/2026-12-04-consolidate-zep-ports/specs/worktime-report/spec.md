## ADDED Requirements

### Requirement: Work time report hours come from booking start and end times
The work time report SHALL compute each booking's hours as the time between its start and end, exactly as the hours, absence and office-day summaries do. ZEP's separate duration value SHALL NOT be used. A booking that ZEP reports as ending at 24:00 SHALL count until midnight. Every booking on a project SHALL count, journeys included.

#### Scenario: Hours equal the booked time span
- **WHEN** an employee has a billable booking from 08:00 to 12:15 and a non-billable booking from 13:00 to 15:00 on the same project
- **THEN** the report entry for that employee and project shows 4.25 billable hours and 2 non-billable hours

#### Scenario: Booking ending at midnight counts until midnight
- **WHEN** ZEP reports a billable booking from 18:00 to 24:00
- **THEN** the report counts 6 billable hours for it

#### Scenario: Report and hours summary agree
- **WHEN** an employee requests both their work time report and their hours summary for the same month
- **THEN** the employee's month total in the report equals the hours summary's total for that month, apart from bookings without a project, which the report leaves out
