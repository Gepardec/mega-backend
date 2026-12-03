# worktime-hours-summary Specification

## Purpose

Summarises an employee's booked hours for a payroll month: total hours, billable hours, billable share, and overtime against the target derived from regular working times and absences.

## Requirements

### Requirement: Hours summary reports total and billable hours
The system SHALL provide an hours summary for a given employee and payroll month. The total hours SHALL be the summed duration of all the employee's time bookings dated in the month, journeys included. The billable hours SHALL be the summed duration of the billable ones among them.

#### Scenario: Total and billable hours are summed
- **WHEN** an employee booked 100 billable hours, 40 non-billable hours and a 6-hour journey that is not billable in the month
- **THEN** the summary reports 146 total hours and 100 billable hours

#### Scenario: No bookings
- **WHEN** an employee has no time bookings in the month
- **THEN** the summary reports 0 total hours and 0 billable hours

### Requirement: Hours summary reports the billable percentage
The summary SHALL report the billable hours as a percentage of the total hours, rounded to two decimal places. When the total hours are 0, the percentage SHALL be 0.

#### Scenario: Billable percentage is computed
- **WHEN** an employee booked 146 total hours of which 100 are billable
- **THEN** the summary reports a billable percentage of 68.49

#### Scenario: No hours yields zero percent
- **WHEN** an employee booked no hours in the month
- **THEN** the summary reports a billable percentage of 0

### Requirement: Overtime is worked hours minus target hours up to the evaluation day
The summary SHALL report overtime as the hours booked up to and including the evaluation day minus the target hours up to and including that day. The evaluation day SHALL be the last day of the month for past months and today for the current month. For future months both sides are 0. Overtime MAY be negative.

#### Scenario: Overtime of a past month
- **WHEN** an employee with 8 regular hours Monday to Friday has no absences in October 2026 (21 working days) and booked 170 hours in that month
- **THEN** the summary reports 2 overtime hours

#### Scenario: Undertime is negative
- **WHEN** the same employee booked 160 hours in October 2026
- **THEN** the summary reports -8 overtime hours

#### Scenario: Current month is evaluated up to today
- **WHEN** today is 2026-11-04, the employee has 8 regular hours Monday to Friday, and has booked 26 hours from 2026-11-02 to 2026-11-04
- **THEN** the summary for November 2026 reports 2 overtime hours

#### Scenario: Future absences do not affect the current month's overtime
- **WHEN** today is 2026-11-04 and the employee has an approved vacation on 2026-11-20
- **THEN** the target hours for November 2026 cover only 2026-11-02 to 2026-11-04 and are not reduced by that vacation

#### Scenario: Weekend work counts as worked hours
- **WHEN** an employee booked 4 hours on Saturday 2026-10-10 in a past month
- **THEN** those 4 hours count towards the worked hours of the overtime calculation

### Requirement: Target hours follow regular working times per day
The target hours SHALL be the sum, over the employee's expected working days up to the evaluation day, of the regular working hours for that weekday from the regular working time valid on that day. Fractional hours SHALL be kept. Days covered by an approved target-reducing absence SHALL contribute 0.

#### Scenario: Fractional regular hours are kept
- **WHEN** an employee has 7.5 regular hours Monday to Friday and no absences in October 2026
- **THEN** the target hours for October 2026 are 157.5

#### Scenario: Regular working time changes mid-month
- **WHEN** an employee has 8 regular hours Monday to Friday until 2026-10-15 and 4 regular hours Monday to Friday from 2026-10-16
- **THEN** the working days up to 2026-10-15 contribute 8 hours each and the later working days 4 hours each

#### Scenario: Holidays have no target
- **WHEN** 2026-10-26 is an Austrian public holiday on a Monday
- **THEN** that day contributes 0 target hours even though the employee normally works Mondays

### Requirement: Only certain absence types reduce the target
Approved absences of every type except home office, conference, external training and compensatory time off SHALL reduce the target hours. Unapproved absences SHALL NOT reduce the target. An absence spanning the month boundary SHALL reduce the target for its days inside the month, and overlapping absences SHALL reduce a day only once.

#### Scenario: Vacation reduces the target
- **WHEN** an employee with 8 regular hours Monday to Friday has an approved vacation from 2026-10-12 to 2026-10-16 and booked 130 hours in October 2026
- **THEN** the target hours are 128 and the summary reports 2 overtime hours

#### Scenario: Compensatory time off does not reduce the target
- **WHEN** an employee with 8 regular hours Monday to Friday takes one approved day of compensatory time off in October 2026 and booked 160 hours
- **THEN** the target hours stay 168 and the summary reports -8 overtime hours

#### Scenario: Home office does not reduce the target
- **WHEN** an employee has approved home office on a working day
- **THEN** that day contributes its full regular hours to the target

#### Scenario: Sick leave starting in the previous month reduces the target
- **WHEN** an employee with 8 regular hours Monday to Friday has an approved sick leave from 2026-09-24 to 2026-10-02
- **THEN** 2026-10-01 and 2026-10-02 contribute 0 target hours for October 2026

### Requirement: Overtime is unknown without regular working times
When no regular working time is known for the employee in the payroll month, the summary SHALL report overtime as unknown while still reporting total hours, billable hours and the billable percentage.

#### Scenario: Employee without regular working times
- **WHEN** no regular working time is recorded for the employee
- **THEN** the summary reports total hours, billable hours and the billable percentage, and reports overtime as unknown

### Requirement: Hours summary requires an employee active in the month
The system SHALL reject an hours summary request for an employee who is not active in the requested payroll month as an unknown employee.

#### Scenario: Employee not active in the month
- **WHEN** an hours summary is requested for an employee whose employment does not cover the requested month
- **THEN** the request fails as an unknown employee
