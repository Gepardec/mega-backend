# Spec Delta

## MODIFIED Requirements

### Requirement: Office management can upload a CSV to bulk-update employee hourly rates
The system SHALL expose a `POST /users/internal-rates` endpoint that accepts a CSV file upload and updates the hourly rate in ZEP for each employee listed. It SHALL be restricted to the `OFFICE_MANAGEMENT` role. Each CSV row SHALL hold ZEP username, hourly rate and effective-from date (ISO), separated by comma or semicolon; lines starting with `#` and blank lines SHALL be ignored. Failures SHALL return a problem with a `code`: `400` for an empty or malformed file, `422` for unknown employees.

#### Scenario: All updates succeed
- **WHEN** an `OFFICE_MANAGEMENT` user uploads a valid CSV with one or more employee rows
- **THEN** the system updates the hourly rate for each employee in ZEP
- **THEN** the system returns `200 OK` with no response body

#### Scenario: File is missing or empty
- **WHEN** an `OFFICE_MANAGEMENT` user uploads a CSV containing only comments, blank lines, or no file at all
- **THEN** the system returns `400 Bad Request` with `code: "INTERNAL_RATES_EMPTY_FILE"`

#### Scenario: CSV contains format errors
- **WHEN** one or more data rows have an incorrect column count, a non-numeric hourly rate, or an unparseable date
- **THEN** the system returns `400 Bad Request` with `code: "INTERNAL_RATES_BAD_FORMAT"` and a `lines` array of the offending rows' 1-based line numbers
- **THEN** no ZEP updates are performed

#### Scenario: CSV references unknown employees
- **WHEN** one or more ZEP usernames in the CSV do not correspond to a known user in the system
- **THEN** the system returns `422 Unprocessable Content` with `code: "INTERNAL_RATES_UNKNOWN_USERS"` and a `lines` array of the unrecognised employees' 1-based line numbers
- **THEN** no ZEP updates are performed

#### Scenario: Non-office-management user is rejected
- **WHEN** an authenticated user without the `OFFICE_MANAGEMENT` role calls `POST /users/internal-rates`
- **THEN** the system returns `403 Forbidden`
