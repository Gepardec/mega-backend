# Spec Delta

## ADDED Requirements

### Requirement: Authenticated employee can retrieve their leaders
The system SHALL expose a `GET /users/me/leaders` endpoint restricted to the `EMPLOYEE` role. It SHALL return the authenticated employee's internal project lead and guild lead by name, as recorded in Personio. A lead that is not set SHALL be returned as `null`. When Personio holds no record for the employee, both leads SHALL be `null`. The response shape is defined by the canonical OpenAPI contract.

#### Scenario: Employee retrieves their leaders
- **WHEN** an authenticated `EMPLOYEE` user whose Personio record names an internal project lead and a guild lead calls `GET /users/me/leaders`
- **THEN** the system returns `200 OK` with both leads set to those names

#### Scenario: A lead that is not set is null
- **WHEN** an authenticated `EMPLOYEE` user whose Personio record has no guild lead calls `GET /users/me/leaders`
- **THEN** the system returns `200 OK` with the guild lead set to `null`

#### Scenario: Employee unknown to Personio
- **WHEN** an authenticated `EMPLOYEE` user without a Personio record calls `GET /users/me/leaders`
- **THEN** the system returns `200 OK` with both leads set to `null`

#### Scenario: Caller without EMPLOYEE role is rejected
- **WHEN** an authenticated user without the `EMPLOYEE` role calls `GET /users/me/leaders`
- **THEN** the system returns `403 Forbidden`

#### Scenario: Unauthenticated request is rejected
- **WHEN** a request without a valid authentication token calls `GET /users/me/leaders`
- **THEN** the system returns `401 Unauthorized`
