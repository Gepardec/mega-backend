# Spec Delta

## MODIFIED Requirements

### Requirement: Active employees can be listed by office management
The system SHALL expose a `GET /users/active` endpoint that returns all employees whose employment periods overlap the previous payroll month. The endpoint SHALL be restricted to the `OFFICE_MANAGEMENT` role. Each entry SHALL identify the employee and carry their current release date, which is `null` when none is set.

#### Scenario: Office management requests active employee list
- **WHEN** an authenticated `OFFICE_MANAGEMENT` user calls `GET /users/active`
- **THEN** the system returns `200 OK` with a list of employees active during the previous calendar month
- **THEN** each entry identifies the employee and carries their release date

#### Scenario: Non-office-management user is rejected
- **WHEN** an authenticated user without the `OFFICE_MANAGEMENT` role calls `GET /users/active`
- **THEN** the system returns `403 Forbidden`

#### Scenario: No employees active in previous month
- **WHEN** no employees have an employment period overlapping the previous calendar month
- **THEN** the system returns `200 OK` with an empty list

### Requirement: Authenticated employee can retrieve their own profile
The system SHALL expose a `GET /users/me` endpoint that returns the profile of the currently authenticated user. The endpoint SHALL be restricted to the `EMPLOYEE` role. The profile SHALL report the user's roles from the closed set `EMPLOYEE`, `OFFICE_MANAGEMENT`, `PROJECT_LEAD`, `PROJECT_COORDINATOR`, `ADMIN` and `SYSTEM`, and whether the user is external. The release date and the Personio ID SHALL be `null` when not available.

#### Scenario: Employee retrieves their own profile
- **WHEN** an authenticated `EMPLOYEE` user calls `GET /users/me`
- **THEN** the system returns `200 OK` with the user's profile

#### Scenario: Roles are reported using the declared role identifiers
- **WHEN** an authenticated `EMPLOYEE` user who also holds the project-lead role calls `GET /users/me`
- **THEN** the reported roles are exactly `EMPLOYEE` and `PROJECT_LEAD`
- **THEN** every reported role is one of `EMPLOYEE`, `OFFICE_MANAGEMENT`, `PROJECT_LEAD`, `PROJECT_COORDINATOR`, `ADMIN`, or `SYSTEM`

#### Scenario: Project coordinator role is reported
- **WHEN** an authenticated `EMPLOYEE` user who also holds the project-lead and project coordinator roles calls `GET /users/me`
- **THEN** the reported roles are exactly `EMPLOYEE`, `PROJECT_LEAD`, and `PROJECT_COORDINATOR`

#### Scenario: Unauthenticated request is rejected
- **WHEN** a request without a valid authentication token calls `GET /users/me`
- **THEN** the system returns `401 Unauthorized`

#### Scenario: Authenticated user without EMPLOYEE role is rejected
- **WHEN** an authenticated user without the `EMPLOYEE` role calls `GET /users/me`
- **THEN** the system returns `403 Forbidden`

#### Scenario: User has no release date set
- **WHEN** an authenticated `EMPLOYEE` user calls `GET /users/me` and their release date has not been set
- **THEN** the system returns `200 OK` with the release date as `null`

#### Scenario: User has no Personio ID
- **WHEN** an authenticated `EMPLOYEE` user calls `GET /users/me` and their Personio ID is not available
- **THEN** the system returns `200 OK` with the Personio ID as `null`

#### Scenario: Internal user is identified correctly
- **WHEN** an authenticated `EMPLOYEE` user whose ZEP username does not start with "e" calls `GET /users/me`
- **THEN** the system returns `200 OK` and reports the user as not external

#### Scenario: External user is identified correctly
- **WHEN** an authenticated `EMPLOYEE` user whose ZEP username starts with "e" calls `GET /users/me`
- **THEN** the system returns `200 OK` and reports the user as external

### Requirement: Office management can upload a CSV to bulk-update employee hourly rates
The system SHALL expose a `POST /users/internal-rates` endpoint that accepts a CSV file upload and updates the hourly rate in ZEP for each employee listed. It SHALL be restricted to the `OFFICE_MANAGEMENT` role. Each CSV row SHALL hold ZEP username, hourly rate and effective-from date (ISO), separated by comma or semicolon; lines starting with `#` and blank lines SHALL be ignored. A validation failure SHALL return `400 Bad Request` with an error code and the affected line numbers.

#### Scenario: All updates succeed
- **WHEN** an `OFFICE_MANAGEMENT` user uploads a valid CSV with one or more employee rows
- **THEN** the system updates the hourly rate for each employee in ZEP
- **THEN** the system returns `200 OK` with no response body

#### Scenario: File is missing or empty
- **WHEN** an `OFFICE_MANAGEMENT` user uploads a CSV containing only comments, blank lines, or no file at all
- **THEN** the system returns `400 Bad Request` with the error code `EMPTY_FILE`

#### Scenario: CSV contains format errors
- **WHEN** one or more data rows have an incorrect column count, a non-numeric hourly rate, or an unparseable date
- **THEN** the system returns `400 Bad Request` with the error code `BAD_FORMAT` and the 1-based line numbers of the offending rows
- **THEN** no ZEP updates are performed

#### Scenario: CSV references unknown employees
- **WHEN** one or more ZEP usernames in the CSV do not correspond to a known user in the system
- **THEN** the system returns `400 Bad Request` with the error code `UNKNOWN_USERS` and the 1-based line numbers of the unrecognised employees
- **THEN** no ZEP updates are performed

#### Scenario: Non-office-management user is rejected
- **WHEN** an authenticated user without the `OFFICE_MANAGEMENT` role calls `POST /users/internal-rates`
- **THEN** the system returns `403 Forbidden`
