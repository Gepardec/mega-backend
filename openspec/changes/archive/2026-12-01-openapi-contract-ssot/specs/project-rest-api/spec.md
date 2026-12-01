# Spec Delta

## MODIFIED Requirements

### Requirement: Project coordinator can list project settings
The system SHALL expose `GET /projects/settings`, restricted to the `PROJECT_COORDINATOR` role, returning the Leistungsnachweis settings of all qualifying projects regardless of who leads them. Each entry SHALL carry the shared project reference, including the project's ZEP link, and whether Leistungsnachweis generation is enabled. Entries SHALL NOT expose the project's ZEP id or billable flag.

#### Scenario: Project coordinator requests the project settings
- **WHEN** an authenticated `PROJECT_COORDINATOR` user calls `GET /projects/settings`
- **THEN** the system returns `200 OK` with the settings of all qualifying projects
- **THEN** each entry carries the project reference with a ZEP link and the Leistungsnachweis flag
- **THEN** no entry exposes the project's ZEP id or billable flag

#### Scenario: Projects the coordinator does not lead are listed
- **WHEN** a project coordinator calls `GET /projects/settings` and a qualifying project exists that the coordinator does not lead
- **THEN** that project is included in the response

#### Scenario: No qualifying projects exist
- **WHEN** no billable, not-yet-ended project exists and a project coordinator calls `GET /projects/settings`
- **THEN** the system returns `200 OK` with an empty list

#### Scenario: Project lead without the coordinator role is rejected
- **WHEN** an authenticated user holding the `PROJECT_LEAD` role but not the `PROJECT_COORDINATOR` role calls `GET /projects/settings`
- **THEN** the system returns `403 Forbidden`

### Requirement: Project coordinator can toggle Leistungsnachweis generation for a project
The system SHALL expose `PUT /projects/{projectId}/leistungsnachweis-enabled`, restricted to the `PROJECT_COORDINATOR` role, which sets the project's Leistungsnachweis flag from a mandatory boolean for any project, led by the caller or not. The change takes effect from the next generation run. On success the system SHALL return `200 OK` with the project's settings entry as listed by `GET /projects/settings`, carrying the persisted flag.

#### Scenario: Coordinator disables Leistungsnachweis for a project
- **WHEN** an authenticated `PROJECT_COORDINATOR` user calls `PUT /projects/{projectId}/leistungsnachweis-enabled` with `enabled=false`
- **THEN** the system persists the disabled flag for that project
- **THEN** the system returns `200 OK` with that project's settings entry, whose flag is disabled
- **THEN** the returned entry references the target project, including its ZEP link

#### Scenario: Coordinator re-enables Leistungsnachweis for a project
- **WHEN** an authenticated `PROJECT_COORDINATOR` user calls the endpoint for a billable project with `enabled=true`
- **THEN** the system persists the enabled flag for that project
- **THEN** the system returns `200 OK` with that project's settings entry, whose flag is enabled

#### Scenario: Coordinator toggles a project they do not lead
- **WHEN** an authenticated `PROJECT_COORDINATOR` user who is not a lead of the target project calls the endpoint with a valid `enabled` value
- **THEN** the system persists the flag and returns `200 OK`

#### Scenario: Missing enabled value is rejected
- **WHEN** a project coordinator calls the endpoint with a request body that has no `enabled` field or has `enabled` set to `null`
- **THEN** the system returns `400 Bad Request`
- **THEN** the project's Leistungsnachweis flag is unchanged

#### Scenario: Project lead without the coordinator role is rejected
- **WHEN** an authenticated user holding the `PROJECT_LEAD` role but not the `PROJECT_COORDINATOR` role calls the endpoint for a project they lead
- **THEN** the system returns `403 Forbidden`
- **THEN** the project's Leistungsnachweis flag is unchanged

#### Scenario: Unknown project identifier
- **WHEN** a project coordinator calls the endpoint with a `projectId` that does not correspond to an existing project
- **THEN** the system returns a not-found error
