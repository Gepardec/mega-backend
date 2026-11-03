# expense-rest-api Specification

## Purpose

Defines how the expense bounded context is exposed over REST: which endpoints expose which expense capability, actor resolution from authentication, role-based access and error responses. The response shapes are defined by the canonical OpenAPI contract.

## Requirements

### Requirement: Expense REST API contract is defined spec-first
The system SHALL define the expense REST API as part of the single canonical application OpenAPI contract, under its own `Expense` tag. The REST adapter SHALL implement the API interface generated from that contract instead of defining a separate handwritten endpoint signature.

#### Scenario: Expense endpoints appear in the canonical contract
- **WHEN** the bundled OpenAPI contract is generated
- **THEN** it contains the expense endpoints grouped under the `Expense` tag

### Requirement: Employee receipt summary endpoint
The system SHALL expose `GET /expenses/receipt-summary/{payrollMonth}` returning the authenticated employee's receipt summary for that payroll month, as defined in the `expense-receipt-summary` capability. When the summary reports the company credit card flag as unknown, the endpoint SHALL still return `200 OK` with that value as `null`.

#### Scenario: Employee retrieves their receipt summary
- **WHEN** an authenticated employee requests `GET /expenses/receipt-summary/2026-10`
- **THEN** the API returns `200 OK` with the employee's receipt summary for October 2026

#### Scenario: Unknown credit card status is returned as null
- **WHEN** an authenticated employee unknown to Personio requests their receipt summary
- **THEN** the API returns `200 OK` and the company credit card flag is `null`

### Requirement: Expense endpoints derive the acting employee from authentication
Expense requests MUST NOT require or accept a caller-supplied employee identifier; the acting employee SHALL be resolved from the authentication context.

#### Scenario: Receipt summary needs no employee identifier
- **WHEN** an authenticated employee requests their receipt summary
- **THEN** the summary is computed for the authenticated employee without an employee identifier in the request

### Requirement: Expense endpoints require the EMPLOYEE role
The receipt summary endpoint MUST require the EMPLOYEE role.

#### Scenario: Caller without EMPLOYEE role is forbidden
- **WHEN** an authenticated caller without the EMPLOYEE role requests `GET /expenses/receipt-summary/2026-10`
- **THEN** the API returns `403 Forbidden`

#### Scenario: Unauthenticated request is rejected
- **WHEN** a request without a valid authentication token requests `GET /expenses/receipt-summary/2026-10`
- **THEN** the API returns `401 Unauthorized`

### Requirement: Expense endpoints report invalid input and unknown employees
The receipt summary endpoint SHALL reject a malformed payroll month with `400 Bad Request`, and SHALL answer `404 Not Found` when the authenticated employee is not active in the requested payroll month.

#### Scenario: Malformed payroll month
- **WHEN** an authenticated employee requests `GET /expenses/receipt-summary/not-a-month`
- **THEN** the API returns `400 Bad Request`

#### Scenario: Employee not active in the requested month
- **WHEN** an authenticated employee requests the receipt summary for a month their employment does not cover
- **THEN** the API returns `404 Not Found`
