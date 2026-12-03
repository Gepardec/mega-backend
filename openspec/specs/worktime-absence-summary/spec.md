# worktime-absence-summary Specification

## Purpose

Summarises an employee's absences for a payroll month: approved absence days per absence type, hours booked as doctor's visits, and the remaining paid vacation, so the employee can check their month at a glance.

## Requirements

### Requirement: Absence summary counts approved absence days per type
The system SHALL provide an absence summary for a given employee and payroll month. For every absence type except home office, it SHALL report the number of days in the month that are both expected working days of the employee and covered by an approved absence of that type. Unapproved absences SHALL NOT be counted.

#### Scenario: A week of vacation counts its working days
- **WHEN** an employee working Monday to Friday has an approved vacation from Monday 2026-10-12 to Sunday 2026-10-18
- **THEN** the summary reports 5 vacation days

#### Scenario: Holidays inside an absence are not counted
- **WHEN** an employee working Monday to Friday has an approved vacation from Monday 2026-10-26 to Tuesday 2026-10-27, and 2026-10-26 is an Austrian public holiday
- **THEN** the summary reports 1 vacation day

#### Scenario: Part-time weekdays are respected
- **WHEN** an employee working Monday to Thursday has an approved vacation from Monday 2026-10-12 to Friday 2026-10-16
- **THEN** the summary reports 4 vacation days

#### Scenario: Unapproved absences are ignored
- **WHEN** an employee has an absence request for two working days that is not approved
- **THEN** those days are not counted for any absence type

#### Scenario: Types without absences report zero
- **WHEN** an employee has no approved absence of a given type in the month
- **THEN** the summary reports 0 days for that type

### Requirement: Absences spanning a month boundary count inside the month
An absence that starts before or ends after the payroll month SHALL contribute exactly its days that fall inside the payroll month.

#### Scenario: Absence started in the previous month
- **WHEN** an employee working Monday to Friday has an approved sick leave from Thursday 2026-09-24 to Friday 2026-10-02
- **THEN** the summary for October 2026 reports 2 paid sick leave days

### Requirement: Overlapping absences of the same type count each day once
When approved absences of the same type overlap, each day SHALL be counted only once for that type.

#### Scenario: Duplicate vacation entries
- **WHEN** an employee has two approved vacations of the same type both covering Monday 2026-10-12 to Tuesday 2026-10-13
- **THEN** the summary reports 2 vacation days

### Requirement: Absence summary reports doctor's visit hours
The summary SHALL report the hours the employee booked on the doctor's visit task of the internal project in the payroll month, as the sum of those bookings' durations. Without such bookings the value SHALL be 0.

#### Scenario: Doctor's visits are summed
- **WHEN** an employee booked 1.5 hours and 2 hours on the doctor's visit task in the month
- **THEN** the summary reports 3.5 doctor's visit hours

#### Scenario: Other internal bookings are not doctor's visits
- **WHEN** an employee booked 4 hours on another task of the internal project and nothing on the doctor's visit task
- **THEN** the summary reports 0 doctor's visit hours

### Requirement: Absence summary reports available vacation days
The summary SHALL report the employee's currently available paid vacation days as recorded in Personio, keeping fractional days. When Personio holds no record or no paid vacation balance for the employee, the value SHALL be reported as unknown.

#### Scenario: Fractional vacation balance is kept
- **WHEN** Personio records an available paid vacation balance of 12.5 days for the employee
- **THEN** the summary reports 12.5 available vacation days

#### Scenario: Employee unknown to Personio
- **WHEN** Personio holds no record for the employee
- **THEN** the summary reports the absence counts and doctor's visit hours, and reports available vacation days as unknown

### Requirement: Absence summary requires an employee active in the month
The system SHALL reject an absence summary request for an employee who is not active in the requested payroll month as an unknown employee.

#### Scenario: Employee not active in the month
- **WHEN** an absence summary is requested for an employee whose employment does not cover the requested month
- **THEN** the request fails as an unknown employee
