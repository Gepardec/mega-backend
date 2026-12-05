# Spec Delta

## MODIFIED Requirements

### Requirement: Expense endpoints report invalid input and unknown employees
The receipt summary endpoint SHALL reject a malformed payroll month with `400 Bad Request`, and SHALL answer `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"` when the authenticated employee is not active in the requested payroll month.

#### Scenario: Malformed payroll month
- **WHEN** an authenticated employee requests `GET /expenses/receipt-summary/not-a-month`
- **THEN** the API returns `400 Bad Request`

#### Scenario: Employee not active in the requested month
- **WHEN** an authenticated employee requests the receipt summary for a month their employment does not cover
- **THEN** the API returns `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"`
