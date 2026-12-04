# shared-application-rest-api Specification

## Purpose

Defines the public REST endpoints that the frontend calls before a user signs in: the runtime configuration it needs to start, and information about the build that is running.

## Requirements

### Requirement: Frontend configuration endpoint
The system SHALL expose `GET /config`, which returns the configuration the frontend needs at startup. That is the OIDC client id, issuer and scope, and the base URLs of ZEP and Personio, which the frontend uses for deep links. The values SHALL come from the deployment's configuration.

#### Scenario: Frontend loads its configuration
- **WHEN** a client requests `GET /config`
- **THEN** the API returns `200 OK` with the configured OIDC client id, issuer and scope and the ZEP and Personio base URLs

### Requirement: Build information endpoint
The system SHALL expose `GET /info`, which returns the running build's version, build date, git commit and git branch, and the time the application instance started. The build date and the start time SHALL be ISO-8601 date-times with a UTC offset.

#### Scenario: Client reads build information
- **WHEN** a client requests `GET /info`
- **THEN** the API returns `200 OK` with the version, build date, commit, branch and start time of the running instance

#### Scenario: Start time is stable for an instance
- **WHEN** a client requests `GET /info` twice from the same running instance
- **THEN** both responses carry the same start time

### Requirement: Application endpoints need no authentication
`GET /config` and `GET /info` SHALL answer requests without an authentication token, because the frontend calls `/config` before it can sign in.

#### Scenario: Unauthenticated configuration request
- **WHEN** a request without an authentication token calls `GET /config`
- **THEN** the API returns `200 OK`

#### Scenario: Unauthenticated build information request
- **WHEN** a request without an authentication token calls `GET /info`
- **THEN** the API returns `200 OK`
