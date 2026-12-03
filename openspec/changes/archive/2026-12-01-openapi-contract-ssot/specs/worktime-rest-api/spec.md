# Spec Delta

## MODIFIED Requirements

### Requirement: Employee warnings endpoint is defined in the work time contract
The system SHALL expose `GET /worktime/warnings/{payrollMonth}` returning the authenticated employee's time-booking warnings for that payroll month, as defined in the `worktime-warnings` capability. It MUST require the EMPLOYEE role. The response SHALL be a flat list; each warning carries its type from the warning-type vocabulary, the day it applies to (`null` for month-level warnings) and its hours (`null` when the type has no quantity). Grouping by type is a client concern.

#### Scenario: Authenticated employee retrieves their warnings for a month
- **WHEN** an authenticated employee requests `GET /worktime/warnings/{payrollMonth}` for a valid month
- **THEN** the API resolves the acting employee from the authentication context
- **THEN** the response is a flat list of warnings, each carrying its type, day and hours

#### Scenario: A booking-convention warning is returned with its type and date
- **WHEN** the employee's month contains a billable booking whose note is marked as internal
- **THEN** the response contains a warning of type `INTERNAL_NOTE_BILLABLE` for the booking's day, with hours `null`

#### Scenario: A warning without a quantity reports null hours
- **WHEN** the response contains a warning whose type carries no hours quantity
- **THEN** that warning reports its hours as `null`

#### Scenario: A month-level warning reports a null date
- **WHEN** the response contains a warning that applies to the whole month rather than a single day
- **THEN** that warning reports its day as `null`

#### Scenario: The endpoint requires no employee identifier
- **WHEN** an authenticated employee requests the warnings endpoint
- **THEN** the request does not require or accept an employee identifier

#### Scenario: Caller without EMPLOYEE role is forbidden
- **WHEN** an authenticated caller without the EMPLOYEE role requests the warnings endpoint
- **THEN** the API rejects the request as forbidden

#### Scenario: Invalid payroll month is rejected
- **WHEN** the warnings endpoint is requested with a malformed payroll month
- **THEN** the API rejects the request as a bad request

## REMOVED Requirements

### Requirement: Work time REST API contract is defined spec-first
**Reason**: The rule applies to every bounded context and is now stated once in `rest-api-conventions` ("The OpenAPI contract is the single source of truth for the API surface").
**Migration**: None. The work time endpoints stay in the canonical OpenAPI contract, and the REST adapters keep implementing the generated interfaces.
