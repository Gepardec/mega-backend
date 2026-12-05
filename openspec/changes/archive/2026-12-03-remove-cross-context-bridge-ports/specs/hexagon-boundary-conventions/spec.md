## MODIFIED Requirements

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

## REMOVED Requirements

### Requirement: Cross-domain user identity resolution uses a dedicated lookup boundary
**Reason**: The dedicated lookup boundary only restated the user repository's existing username lookup, and its implementation read the user persistence model directly. That breaks the rule that another aggregate's persistence model stays private.
**Migration**: Resolve a user from a ZEP username through the user repository's username lookup and use the identifier of the returned user.
