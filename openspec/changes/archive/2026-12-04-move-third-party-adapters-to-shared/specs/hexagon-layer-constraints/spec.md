## ADDED Requirements

### Requirement: Third-party systems are reached only from the shared outbound adapter
The hexagon SHALL reach ZEP, Personio and mail servers only from the shared outbound adapter. No other hexagon class SHALL depend on the legacy ZEP or Personio integration code, the Jakarta Mail API or the Quarkus mailer. An ArchUnit test SHALL enforce this.

#### Scenario: Topic adapter uses legacy ZEP code
- **WHEN** a class outside the shared outbound adapter depends on the legacy ZEP integration code
- **THEN** the architecture test fails

#### Scenario: Topic adapter sends mail directly
- **WHEN** a class outside the shared outbound adapter depends on the Jakarta Mail API or the Quarkus mailer
- **THEN** the architecture test fails

#### Scenario: Shared adapter implements a topic's port
- **WHEN** a class in the shared outbound adapter implements a ZEP, Personio or mail port declared by a topic
- **THEN** the architecture test passes

### Requirement: Application services do not call inbound use cases
Application services SHALL NOT depend on inbound use case interfaces, neither of their own topic nor of another. Only inbound adapters drive use cases. Application services reuse repositories, outbound ports and domain logic instead. An ArchUnit test SHALL enforce this.

#### Scenario: Service injects another use case
- **WHEN** an application service depends on an inbound use case interface
- **THEN** the architecture test fails

#### Scenario: Service implements its own use case
- **WHEN** an application service implements its inbound use case interface and uses the records declared next to it
- **THEN** the architecture test passes
