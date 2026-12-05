# Spec Delta

## ADDED Requirements

### Requirement: Work time report and warnings report an employee not active in the month
The work time report and the warnings endpoint SHALL answer `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"` when the authenticated actor is not active in the requested payroll month.

#### Scenario: Work time report for a month the actor isn't active in
- **WHEN** an authenticated actor requests `GET /worktime/2020-01?capacity=EMPLOYEE` for a month their employment does not cover
- **THEN** the API returns `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"`

#### Scenario: Warnings for a month the employee isn't active in
- **WHEN** an authenticated employee requests their warnings for a month their employment does not cover
- **THEN** the API returns `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"`

## MODIFIED Requirements

### Requirement: Employee summary endpoints report invalid input and unknown employees
The absence summary, office-day summary and hours summary endpoints SHALL resolve the acting employee from the authentication context without accepting an employee identifier. They SHALL reject a malformed payroll month with `400 Bad Request` and answer `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"` when the employee is not active in the requested month.

#### Scenario: Malformed payroll month
- **WHEN** an authenticated employee requests `GET /worktime/office-day-summary/not-a-month`
- **THEN** the API returns `400 Bad Request`

#### Scenario: Employee not active in the requested month
- **WHEN** an authenticated employee requests `GET /worktime/hours-summary/2020-01` for a month their employment does not cover
- **THEN** the API returns `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"`
