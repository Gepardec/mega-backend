# worktime-office-day-summary Specification

## Purpose

Reports how many of an employee's working days in a payroll month are spent in the office, working from home, and on Fridays in the office, derived from the employee's expected working days and approved absences.

## Requirements

### Requirement: Office days are expected working days without approved absences
The system SHALL provide an office-day summary for a given employee and payroll month. The office days SHALL be the number of the employee's expected working days in the month that are not covered by any approved absence. Home office counts as an absence for this purpose. The whole payroll month SHALL be considered, including days after today.

#### Scenario: Full month in the office
- **WHEN** an employee working Monday to Friday has no approved absences in October 2026, which has 21 working days after excluding the public holiday on 2026-10-26
- **THEN** the summary reports 21 office days

#### Scenario: Home office and vacation reduce office days
- **WHEN** an employee working Monday to Friday has approved home office on 2026-10-06 and 2026-10-09 and an approved vacation from 2026-10-12 to 2026-10-16
- **THEN** the summary reports 14 office days for October 2026

#### Scenario: Unapproved absences do not reduce office days
- **WHEN** an employee's only absence in the month is a vacation request that is not approved
- **THEN** the office days equal the number of expected working days

#### Scenario: Overlapping absences reduce a day once
- **WHEN** an approved home office and an approved vacation both cover the same working day
- **THEN** that day reduces the office days by exactly 1

### Requirement: Expected working days follow the employee's working weekdays and employment
The expected working days SHALL be the days of the payroll month that are not weekends or Austrian public holidays, fall on a weekday with regular working hours for the employee, and are on or after the employee's employment start.

#### Scenario: Part-time employee
- **WHEN** an employee working Monday to Thursday has no approved absences in October 2026
- **THEN** the summary reports 16 office days and 0 Fridays in the office

#### Scenario: Employment starts mid-month
- **WHEN** an employee working Monday to Friday starts their employment on 2026-10-19 and has no approved absences
- **THEN** the summary reports 9 office days for October 2026

### Requirement: Office-day summary reports home-office days
The summary SHALL report the number of expected working days in the month covered by an approved home-office absence.

#### Scenario: Home-office days are counted
- **WHEN** an employee has approved home office on two expected working days and on one Saturday
- **THEN** the summary reports 2 home-office days

### Requirement: Office-day summary reports Fridays in the office
The summary SHALL report the number of expected working days in the month that are Fridays and not covered by any approved absence.

#### Scenario: Fridays at the office
- **WHEN** an employee working Monday to Friday has approved home office on Friday 2026-10-09 and an approved vacation from 2026-10-12 to 2026-10-16
- **THEN** the summary reports 3 Fridays in the office for October 2026

### Requirement: Office-day summary requires an employee active in the month
The system SHALL reject an office-day summary request for an employee who is not active in the requested payroll month as an unknown employee.

#### Scenario: Employee not active in the month
- **WHEN** an office-day summary is requested for an employee whose employment does not cover the requested month
- **THEN** the request fails as an unknown employee
