# Spec Delta

## MODIFIED Requirements

### Requirement: Work time endpoint access follows employee and project-lead roles
The system SHALL secure work time REST endpoints by caller role. The work time report endpoint MUST require the role of the requested capacity: the EMPLOYEE role for `capacity=EMPLOYEE` and the PROJECT_LEAD role for `capacity=CONTROLLING`. The warnings, absence summary, office-day summary and hours summary endpoints MUST require the EMPLOYEE role.

#### Scenario: Caller without EMPLOYEE role cannot access the employee work time endpoint
- **WHEN** an authenticated caller without the EMPLOYEE role requests the work time report with `capacity=EMPLOYEE`
- **THEN** the API rejects the request as forbidden

#### Scenario: Caller without PROJECT_LEAD role cannot access the project lead work time endpoint
- **WHEN** an authenticated caller without the PROJECT_LEAD role requests the work time report with `capacity=CONTROLLING`
- **THEN** the API rejects the request as forbidden

#### Scenario: Project lead can read the work time report in both capacities
- **WHEN** an authenticated caller holding both the EMPLOYEE and the PROJECT_LEAD role requests the work time report once with `capacity=EMPLOYEE` and once with `capacity=CONTROLLING`
- **THEN** the API accepts both requests

#### Scenario: Caller without EMPLOYEE role cannot access the employee summaries
- **WHEN** an authenticated caller without the EMPLOYEE role requests `GET /worktime/absence-summary/2026-10`, `GET /worktime/office-day-summary/2026-10` or `GET /worktime/hours-summary/2026-10`
- **THEN** the API rejects each request as forbidden

## ADDED Requirements

### Requirement: Employee absence summary endpoint
The system SHALL expose `GET /worktime/absence-summary/{payrollMonth}` returning the authenticated employee's absence summary for that payroll month, as defined in the `worktime-absence-summary` capability. The response shape is defined by the canonical OpenAPI contract.

#### Scenario: Employee retrieves their absence summary
- **WHEN** an authenticated employee requests `GET /worktime/absence-summary/2026-10`
- **THEN** the API returns `200 OK` with the employee's absence summary for October 2026

### Requirement: Employee office-day summary endpoint
The system SHALL expose `GET /worktime/office-day-summary/{payrollMonth}` returning the authenticated employee's office-day summary for that payroll month, as defined in the `worktime-office-day-summary` capability. The response shape is defined by the canonical OpenAPI contract.

#### Scenario: Employee retrieves their office-day summary
- **WHEN** an authenticated employee requests `GET /worktime/office-day-summary/2026-10`
- **THEN** the API returns `200 OK` with the employee's office-day summary for October 2026

### Requirement: Employee hours summary endpoint
The system SHALL expose `GET /worktime/hours-summary/{payrollMonth}` returning the authenticated employee's hours summary for that payroll month, as defined in the `worktime-hours-summary` capability. The response shape is defined by the canonical OpenAPI contract.

#### Scenario: Employee retrieves their hours summary
- **WHEN** an authenticated employee requests `GET /worktime/hours-summary/2026-10`
- **THEN** the API returns `200 OK` with the employee's hours summary for October 2026

### Requirement: Unknown summary values are returned as null
When a summary reports a value as unknown, the absence summary, office-day summary and hours summary endpoints SHALL still return `200 OK` and SHALL return that value as `null`.

#### Scenario: Unknown vacation balance
- **WHEN** an authenticated employee unknown to Personio requests their absence summary
- **THEN** the API returns `200 OK` and the available vacation days are `null`

#### Scenario: Unknown overtime
- **WHEN** an authenticated employee without regular working times requests their hours summary
- **THEN** the API returns `200 OK` and the overtime is `null`

### Requirement: Employee summary endpoints report invalid input and unknown employees
The absence summary, office-day summary and hours summary endpoints SHALL resolve the acting employee from the authentication context without accepting an employee identifier. They SHALL reject a malformed payroll month with `400 Bad Request` and answer `404 Not Found` when the employee is not active in the requested month.

#### Scenario: Malformed payroll month
- **WHEN** an authenticated employee requests `GET /worktime/office-day-summary/not-a-month`
- **THEN** the API returns `400 Bad Request`

#### Scenario: Employee not active in the requested month
- **WHEN** an authenticated employee requests `GET /worktime/hours-summary/2020-01` for a month their employment does not cover
- **THEN** the API returns `404 Not Found`
