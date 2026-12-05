# Hexagon Boundary Conventions

## Purpose

Defines shared boundary conventions for the hexagon backend, including authenticated actor resolution, shared kernel ownership, identifier-based aggregate references, dedicated identity lookup boundaries, and isolation from legacy compatibility concerns.

## Requirements

### Requirement: Hexagon inbound adapters use one shared authenticated actor context
The hexagon SHALL provide one shared request-scoped authenticated actor context for inbound adapters. Hexagon REST adapters MUST resolve the acting user through that shared context and MUST pass explicit actor identifiers into use cases instead of introducing domain-specific actor resolver components.

#### Scenario: Month-end adapter resolves the acting user through the shared context
- **WHEN** a month-end REST adapter needs the acting user for a request
- **THEN** it obtains the actor identity from the shared authenticated actor context and passes the actor identifier into the month-end use case

#### Scenario: Worktime adapter resolves the acting user through the shared context
- **WHEN** a worktime REST adapter needs the acting user for a request
- **THEN** it uses the same shared authenticated actor context instead of a worktime-specific actor resolver

### Requirement: Shared kernel ownership is limited to stable cross-cutting concepts
The hexagon SHALL define a small shared kernel for concepts that are reused across multiple hexagon domains and express the same meaning everywhere. Identity value objects, shared authorization vocabulary, and authenticated actor abstractions MUST live in that shared kernel, while domain-specific snapshots and read models MUST remain in the consuming domain. `UserId`, `ProjectId`, and `Email` are designated shared kernel residents and MUST be defined in `shared/domain/model/` (`com.gepardec.mega.hexagon.shared.domain.model`). No module domain MAY define its own copy of these types.

#### Scenario: Shared identity concern is promoted to the shared kernel
- **WHEN** a concept is reused by multiple hexagon domains as the same identity or authorization concern
- **THEN** that concept is defined once in the shared kernel instead of being duplicated in each domain

#### Scenario: UserId is sourced from the shared kernel
- **WHEN** any hexagon module references a user identity value
- **THEN** it imports `UserId` from `com.gepardec.mega.hexagon.shared.domain.model`

#### Scenario: ProjectId is sourced from the shared kernel
- **WHEN** any hexagon module references a project identity value
- **THEN** it imports `ProjectId` from `com.gepardec.mega.hexagon.shared.domain.model`

#### Scenario: Email is sourced from the shared kernel
- **WHEN** any hexagon module references an email identity value
- **THEN** it imports `Email` from `com.gepardec.mega.hexagon.shared.domain.model`

#### Scenario: Domain-shaped read model remains local
- **WHEN** a type exists to express month-end or worktime specific context
- **THEN** that type remains in the consuming domain rather than being moved into the shared kernel

### Requirement: Inbound ports belong in the application layer
Driver port interfaces (`*UseCase`) define how the outside world drives the application. They are application boundary contracts and MUST be placed in the module's `application.port.inbound` package (`<module>.application.port.inbound`). Supporting boundary-specific contract types that exist only for that inbound API, such as sync result records, SHOULD live there as well. Implementations remain in the module's `application` package. No `*UseCase` interface SHALL reside in a `application.port.inbound` package.

#### Scenario: Use case interface lives in the inbound application port package
- **WHEN** a new use case interface is defined for a hexagon module
- **THEN** it is placed in `<module>.application.port.inbound`

#### Scenario: Supporting inbound contract record lives next to the use case interface
- **WHEN** a module defines a boundary-specific record that exists only to support an inbound use case contract
- **THEN** it is placed in `<module>.application.port.inbound`

#### Scenario: No use case interface in application.port.inbound
- **WHEN** the source tree is examined
- **THEN** no `*UseCase` interface exists under any `application.port.inbound` package

### Requirement: Cross-aggregate persistence references remain identifier-based
Hexagon persistence models MUST represent references to other aggregates with identifiers or identifier collections unless both objects belong to the same aggregate boundary. Code that needs more context for such a reference MUST load the referenced aggregate through that aggregate's own repository boundary. It MUST NOT introduce a feature-specific copy boundary, translation layer or projection type that only restates the referenced aggregate.

#### Scenario: Month-end task persists cross-domain references as identifiers
- **WHEN** a month-end task refers to a project, subject employee, or eligible actors
- **THEN** the persistence model stores identifier values
- **THEN** the application loads the referenced projects and users from their repositories when it needs their details

#### Scenario: New domain needs foreign aggregate details
- **WHEN** a hexagon feature needs project or user details
- **THEN** it reads the project or user aggregate through that aggregate's repository boundary
- **THEN** no persistence relationship to the foreign aggregate is introduced
- **THEN** no feature-specific boundary or projection type is introduced that only copies the foreign aggregate's data

#### Scenario: Another aggregate's persistence model stays private
- **WHEN** code outside an aggregate's own persistence adapter needs that aggregate
- **THEN** it does not use that aggregate's persistence entity or persistence repository directly

### Requirement: Legacy compatibility is isolated from hexagon domain packages
When the hexagon must temporarily interoperate with legacy application concerns, the compatibility code MUST be isolated behind shared boundary components rather than being copied across hexagon domain packages. New shared hexagon concerns MUST be introduced in hexagon-owned packages instead of depending directly on legacy domain helpers.

#### Scenario: Shared authorization concern is reused by multiple hexagon domains
- **WHEN** multiple hexagon domains need the same authorization or actor-boundary concern
- **THEN** the concern is implemented in a shared hexagon-owned boundary component and any legacy bridge is isolated there

#### Scenario: New hexagon feature needs a shared helper already leaking from legacy code
- **WHEN** a new hexagon feature needs a shared cross-cutting helper that currently lives in legacy code
- **THEN** the implementation extracts or bridges that concern through a shared hexagon-owned boundary instead of adding another direct legacy import inside the feature domain

### Requirement: Topics form one application
The hexagon's topics SHALL be organisational units of one application, not bounded contexts. Any topic MAY use another topic's domain model, repositories and outbound ports directly. No topic SHALL introduce a port, adapter or projection type that only copies another topic's data.

#### Scenario: Month-end reads users directly
- **WHEN** a month-end use case needs user data
- **THEN** it uses the user repository directly, without a month-end specific port

#### Scenario: User reads month-end tasks directly
- **WHEN** a user use case needs month-end task state
- **THEN** it uses the month-end task repository directly

### Requirement: Third-party ports belong to the topic that needs them
A port to ZEP, Personio or a mail server SHALL be declared by the topic whose domain types it returns or accepts. Its implementation SHALL live in the shared outbound adapter, grouped by third-party system. Other topics MAY use the port directly.

#### Scenario: Port declared by its topic, implemented in shared
- **WHEN** worktime needs absences from ZEP
- **THEN** worktime declares the port
- **THEN** its implementation lives in the shared ZEP adapter

#### Scenario: Another topic uses the port
- **WHEN** month-end needs an employee's ZEP absences
- **THEN** it uses the worktime absence port directly

### Requirement: Hexagon failures carry a stable code and a transport-neutral category
A failure that hexagon domain or application code raises to reject a request SHALL carry a code from one shared catalogue and a category from a shared, transport-neutral vocabulary: not found, forbidden, conflict, unprocessable or invalid. Both SHALL be fixed per reason, not per throw site; topics raising the same reason SHALL share its code. Domain and application code SHALL NOT choose status codes; one shared inbound translation SHALL map categories to HTTP statuses.

#### Scenario: New domain failure declares its code and category
- **WHEN** a hexagon topic introduces a failure for a reason not yet in the catalogue
- **THEN** the catalogue gains one code for that reason with one of the shared categories, without referring to HTTP

#### Scenario: Inbound adapter translates the category
- **WHEN** a hexagon failure with category "not found" reaches the HTTP boundary
- **THEN** the API responds with `404` and the failure's code, without topic-specific mapping code

#### Scenario: Shared authorization failure uses the shared category
- **WHEN** the shared authenticated-actor or role check rejects a request
- **THEN** the failure has the "forbidden" category and the API responds with `403` and `code: "FORBIDDEN"`

### Requirement: Broken invariants are not classified as caller errors
A failure caused by inconsistent stored data or a broken invariant, which no different request could have avoided, SHALL NOT carry an error code or category. It SHALL surface as an unexpected server error.

#### Scenario: Data inconsistency is not reported as a caller error
- **WHEN** resolving the authenticated actor finds more than one user with the same email
- **THEN** the failure surfaces as an unexpected server error, not as "forbidden"
