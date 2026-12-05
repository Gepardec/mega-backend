# rest-api-conventions Specification

## Purpose

Defines the REST conventions that apply to every topic's API: the OpenAPI contract as the single source of truth for the API surface, actor resolution from authentication, the meaning of the common error statuses, and how unknown values are returned.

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
- **THEN** the API returns `401 Unauthorized` with a problem body without `code`

#### Scenario: Caller without the required role
- **WHEN** an authenticated caller without the role an endpoint requires calls that endpoint
- **THEN** the API returns `403 Forbidden` with `code: "FORBIDDEN"`

### Requirement: Malformed request input is rejected with 400
An endpoint SHALL answer `400 Bad Request` when a path or query parameter cannot be parsed, such as a malformed payroll month, or when a required parameter is missing.

#### Scenario: Malformed payroll month
- **WHEN** an authenticated caller with the required role requests an endpoint with a payroll month that is not in `yyyy-MM` format
- **THEN** the API returns `400 Bad Request` with a problem body without `code` and without `violations`

#### Scenario: Missing required query parameter
- **WHEN** an authenticated caller with the required role omits a required query parameter
- **THEN** the API returns `400 Bad Request` with a problem body without `code`

### Requirement: Unknown values are returned as null
When a capability reports a value as unknown, the endpoint SHALL still answer successfully and SHALL return that value as `null`. The field SHALL be present in the response rather than omitted.

#### Scenario: Unknown value in a summary
- **WHEN** an authenticated employee unknown to Personio requests a summary that includes a Personio-derived value
- **THEN** the API returns `200 OK` and the response contains that field with the value `null`

### Requirement: Every error response is a problem detail
Every response with a 4xx or 5xx status SHALL use media type `application/problem+json` and an RFC 9457 body containing `status` (the status code as a number), `title` (its standard reason phrase) and `instance` (the request path). The body MAY contain `detail`, an explanation meant for developers, not end users. The body SHALL NOT contain `type`, so clients treat every problem's type as `about:blank`. Successful responses SHALL keep their media type and shape.

#### Scenario: Unknown resource returns a problem
- **WHEN** a client completes a month-end task that does not exist
- **THEN** the API responds with `404` and media type `application/problem+json`
- **THEN** the body contains `status: 404`, `title: "Not Found"` and `instance` equal to the request path
- **THEN** the body contains no `type` member

#### Scenario: Unknown route returns a problem
- **WHEN** a client calls a path that no endpoint serves
- **THEN** the API responds with `404` and a problem body without `code`

#### Scenario: Successful responses are unaffected
- **WHEN** a request succeeds
- **THEN** the response keeps its media type and body shape and is not wrapped in a problem or envelope

### Requirement: Rejections for a specific reason carry a stable code
When a request is rejected for a specific reason, a business rule or an input check of one endpoint, the problem SHALL contain a `code` member naming that reason, in upper-case words joined by underscores, for example `TASK_NOT_FOUND`. Each reason SHALL have exactly one code across the API, whichever endpoint raises it, and SHALL keep it across releases. Every `403` rejection SHALL have the code `FORBIDDEN`.

#### Scenario: Business-rule rejection carries its code
- **WHEN** a client resolves a month-end clarification that does not exist
- **THEN** the API responds with `404` and `code: "CLARIFICATION_NOT_FOUND"`

#### Scenario: Missing role carries the shared code
- **WHEN** an authenticated user without the required role calls a role-restricted endpoint
- **THEN** the API responds with `403` and `code: "FORBIDDEN"`

#### Scenario: Ineligible actor carries the shared code
- **WHEN** an authenticated user completes a month-end task they are not an eligible actor of
- **THEN** the API responds with `403` and `code: "FORBIDDEN"`

#### Scenario: One reason has one code across endpoints
- **WHEN** an authenticated employee not active in a month requests their work time report and their expense receipt summary for that month
- **THEN** both responses are `422` with `code: "EMPLOYEE_NOT_ACTIVE"`

### Requirement: Generic problems carry no code
Problems for authentication failures, input validation, unmatched routes, malformed request bodies, failing external systems and unexpected server errors SHALL NOT contain `code`. Clients identify them by `status` and, for input validation, by the presence of `violations`.

#### Scenario: Unauthenticated request carries no code
- **WHEN** a request without valid authentication calls a protected endpoint
- **THEN** the API responds with `401` and a problem body without `code`

#### Scenario: Unhandled error carries no code
- **WHEN** a request fails because of an unexpected server-side error
- **THEN** the API responds with `500` and a problem body without `code`

### Requirement: Rejections use the status of their kind
A topic's rejection SHALL use `404` when the object the request URL addresses doesn't exist, `403` when the acting user may not perform the operation, `409` when the current state of the addressed object doesn't allow the operation, and `422` when the request is well-formed but what it refers to or asks for doesn't fit the domain. An object named only in the request body SHALL NOT yield `404`. `400` SHALL be reserved for requests that break the contract or whose content is malformed.

#### Scenario: Editing a closed clarification
- **WHEN** the creator edits the text of, or deletes, a clarification that is already done
- **THEN** the API responds with `409` and `code: "CLARIFICATION_CLOSED"`

#### Scenario: Clarification about an employee outside the project
- **WHEN** an authenticated user creates a clarification about an employee who isn't assigned to the project in that month
- **THEN** the API responds with `422` and `code: "EMPLOYEE_NOT_ASSIGNED_TO_PROJECT"`

#### Scenario: Clarification for a project without an active lead
- **WHEN** an authenticated user creates a clarification, directly or through premature month-end preparation, for a project that has no active project lead in that month
- **THEN** the API responds with `422` and `code: "NO_ELIGIBLE_PROJECT_LEAD"`

### Requirement: Faults the caller cannot fix are server errors
A failure that no different request could have avoided SHALL NOT be reported as a 4xx. It SHALL surface as `500` without `code` or `detail`. This covers stored data that breaks a structural rule of a domain object, a user without the ZEP username a read needs, and several users sharing the authenticated user's email.

#### Scenario: Stored data that breaks a structural rule
- **WHEN** a request loads a month-end task or clarification whose stored state breaks a structural rule, for example a completed task without a completing actor
- **THEN** the API responds with `500` and a problem body without `code` and without `detail`

#### Scenario: User without ZEP username
- **WHEN** an authenticated user without a ZEP username requests their work time report
- **THEN** the API responds with `500` and a problem body without `code` and without `detail`

#### Scenario: Ambiguous actor resolution
- **WHEN** the authenticated user's email matches more than one user record
- **THEN** the API responds with `500` and a problem body without `code`
- **THEN** the body does not contain the email address

### Requirement: Input validation errors list each violation
When a request lacks a mandatory parameter or body field, or a value is outside its declared constraints, the API SHALL respond with `400` and a problem without `code` whose `violations` array has at least one entry. Each entry SHALL have `field` (the parameter name or the path to the body property), `in` (`path`, `query`, `header`, `form`, `body`, or `?` when the location can't be determined) and `message`.

#### Scenario: Missing mandatory body field
- **WHEN** a project coordinator calls `PUT /projects/{projectId}/leistungsnachweis-enabled` with a body lacking `enabled`
- **THEN** the API responds with `400` and a problem body without `code`
- **THEN** `violations` contains an entry with `field: "enabled"` and `in: "body"`

#### Scenario: Blank clarification text
- **WHEN** a client creates a clarification or edits its text with a value that is empty or only whitespace
- **THEN** the API responds with `400`, a problem body without `code`, and a `violations` entry with `field: "text"` and `in: "body"`

### Requirement: Unreadable input is rejected without violations
A path or query value that can't be parsed into its declared type SHALL be rejected with a 4xx problem without `code` and without `violations`; the exact status is the framework's default. A request body that isn't well-formed JSON, or holds a value that can't be read as its declared type, SHALL be rejected with `400` and a problem without `code` and without `violations`, which MAY name the property in a `field` member.

#### Scenario: Body value of the wrong type
- **WHEN** a project coordinator calls `PUT /projects/{projectId}/leistungsnachweis-enabled` with `enabled` set to a string that isn't a boolean
- **THEN** the API responds with `400` and a problem body without `code` and without `violations`

### Requirement: Server errors do not disclose internals
A problem with a 5xx status SHALL NOT contain `detail`, exception messages, exception class names, stack traces, SQL or personal data. A problem with a 4xx status SHALL NOT contain stack traces or personal data such as email addresses.

#### Scenario: Unexpected failure hides the cause
- **WHEN** an endpoint fails with an unexpected exception whose message contains internal details
- **THEN** the API responds with `500` and a problem body without `code`
- **THEN** the body contains neither `detail` nor any part of the exception message

### Requirement: Failures of external systems do not leak through
When an external system the API calls, such as ZEP, answers with an HTTP error status, the API SHALL respond with `502` and a problem without `code` and without `detail`, whatever status the external system returned. Failing to reach the external system at all, for example on a timeout, SHALL surface as an unexpected server error.

#### Scenario: External system rejects the call
- **WHEN** a client requests their work time report and ZEP answers the API's call with `404`
- **THEN** the API responds with `502` and a problem body without `code` and without `detail`

#### Scenario: External system authentication failure is not the caller's
- **WHEN** ZEP answers a call the API makes for an authenticated user with `401`
- **THEN** the API responds with `502`, not `401`

### Requirement: An employee not active in the requested month is reported with 422
When a capability rejects a request because the authenticated employee is not active in the requested payroll month, the endpoint exposing it SHALL answer `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"`.

#### Scenario: Employee not active in the requested month
- **WHEN** an authenticated employee requests their summary for a month their employment does not cover
- **THEN** the API returns `422 Unprocessable Content` with `code: "EMPLOYEE_NOT_ACTIVE"`
