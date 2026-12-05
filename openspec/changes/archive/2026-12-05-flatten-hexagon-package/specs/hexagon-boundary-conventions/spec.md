## MODIFIED Requirements

### Requirement: Shared kernel ownership is limited to stable cross-cutting concepts
The hexagon SHALL define a small shared kernel for concepts that are reused across multiple hexagon domains and express the same meaning everywhere. Identity value objects, shared authorization vocabulary, and authenticated actor abstractions MUST live in that shared kernel, while domain-specific snapshots and read models MUST remain in the consuming domain. `UserId`, `ProjectId`, and `Email` are designated shared kernel residents and MUST be defined in the shared kernel's domain model. No module domain MAY define its own copy of these types.

#### Scenario: Shared identity concern is promoted to the shared kernel
- **WHEN** a concept is reused by multiple hexagon domains as the same identity or authorization concern
- **THEN** that concept is defined once in the shared kernel instead of being duplicated in each domain

#### Scenario: UserId is sourced from the shared kernel
- **WHEN** any hexagon module references a user identity value
- **THEN** it uses the `UserId` defined in the shared kernel

#### Scenario: ProjectId is sourced from the shared kernel
- **WHEN** any hexagon module references a project identity value
- **THEN** it uses the `ProjectId` defined in the shared kernel

#### Scenario: Email is sourced from the shared kernel
- **WHEN** any hexagon module references an email identity value
- **THEN** it uses the `Email` defined in the shared kernel

#### Scenario: Domain-shaped read model remains local
- **WHEN** a type exists to express month-end or worktime specific context
- **THEN** that type remains in the consuming domain rather than being moved into the shared kernel

## ADDED Requirements

### Requirement: Use cases are inbound ports of the application layer
Driver port interfaces (`*UseCase`) define how the outside world drives the application. They are application boundary contracts and MUST be declared among the inbound ports of the module's application layer, never in a domain layer. Supporting contract types that exist only for that inbound API, such as sync result records, SHOULD live next to them. Implementations remain in the module's application layer.

#### Scenario: Use case interface is an application-layer inbound port
- **WHEN** a new use case interface is defined for a module
- **THEN** it is declared among the inbound ports of that module's application layer

#### Scenario: Supporting inbound contract record lives next to the use case interface
- **WHEN** a module defines a boundary-specific record that exists only to support an inbound use case contract
- **THEN** it is declared next to that use case interface

#### Scenario: No use case interface in a domain layer
- **WHEN** the source tree is examined
- **THEN** no `*UseCase` interface is declared in any domain layer

## REMOVED Requirements

### Requirement: Inbound ports belong in the application layer
**Reason**: It named packages and its last sentence contradicted its first; restated as "Use cases are inbound ports of the application layer".
**Migration**: None; the rule is unchanged.

### Requirement: Legacy compatibility is isolated from hexagon domain packages
**Reason**: The legacy code is gone; there is nothing left to bridge or isolate.
**Migration**: None. Shared cross-cutting concerns follow "Shared kernel ownership is limited to stable cross-cutting concepts".
