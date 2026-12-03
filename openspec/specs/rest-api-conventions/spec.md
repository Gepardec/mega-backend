# rest-api-conventions Specification

## Purpose

Defines the REST conventions that apply to every bounded context's API: the OpenAPI contract as the single source of truth for the API surface, actor resolution from authentication, the meaning of the common error statuses, and how unknown values are returned.

## Requirements

### Requirement: The OpenAPI contract is the single source of truth for the API surface
The system SHALL define every REST endpoint in one canonical OpenAPI contract, which MAY be split across referenced files and SHALL be bundled for code generation. The contract SHALL be the only place that defines paths, parameters, request and response shapes, field names, nullability and enumerations. REST adapters SHALL implement the API interfaces generated from it instead of defining handwritten endpoint signatures.

#### Scenario: A contract change reaches the generated API
- **WHEN** an endpoint, field or enumeration is added to or changed in the OpenAPI contract
- **THEN** the generated API interfaces and models reflect that change after the next build

#### Scenario: Served API matches the contract
- **WHEN** a client calls any REST endpoint of the hexagon backend
- **THEN** the path, parameters and response shape it observes are the ones the OpenAPI contract declares

### Requirement: Actor-scoped endpoints resolve the actor from authentication
Endpoints that act for or read data of the calling user SHALL resolve that user from the authentication context. They MUST NOT require or accept a caller-supplied identifier of the acting user.

#### Scenario: Self-service read needs no user identifier
- **WHEN** an authenticated employee requests an endpoint that returns their own data
- **THEN** the data is returned for the authenticated employee and the request carries no identifier of the acting user

### Requirement: Missing authentication and missing roles are rejected uniformly
Every endpoint that requires authentication SHALL answer `401 Unauthorized` to a request without a valid authentication token. Every endpoint restricted to a role SHALL answer `403 Forbidden` to an authenticated caller who lacks that role.

#### Scenario: Request without a token
- **WHEN** a request without a valid authentication token calls an endpoint that requires authentication
- **THEN** the API returns `401 Unauthorized`

#### Scenario: Caller without the required role
- **WHEN** an authenticated caller without the role an endpoint requires calls that endpoint
- **THEN** the API returns `403 Forbidden`

### Requirement: Malformed request input is rejected with 400
An endpoint SHALL answer `400 Bad Request` when a path or query parameter cannot be parsed, such as a malformed payroll month, or when a required parameter is missing.

#### Scenario: Malformed payroll month
- **WHEN** an authenticated caller with the required role requests an endpoint with a payroll month that is not in `yyyy-MM` format
- **THEN** the API returns `400 Bad Request`

#### Scenario: Missing required query parameter
- **WHEN** an authenticated caller with the required role omits a required query parameter
- **THEN** the API returns `400 Bad Request`

### Requirement: An unknown employee for the requested month is reported with 404
When a capability rejects a request because the employee is not active in the requested payroll month, the endpoint exposing it SHALL answer `404 Not Found`.

#### Scenario: Employee not active in the requested month
- **WHEN** an authenticated employee requests their summary for a month their employment does not cover
- **THEN** the API returns `404 Not Found`

### Requirement: Unknown values are returned as null
When a capability reports a value as unknown, the endpoint SHALL still answer successfully and SHALL return that value as `null`. The field SHALL be present in the response rather than omitted.

#### Scenario: Unknown value in a summary
- **WHEN** an authenticated employee unknown to Personio requests a summary that includes a Personio-derived value
- **THEN** the API returns `200 OK` and the response contains that field with the value `null`
