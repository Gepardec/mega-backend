# Spec Delta

## ADDED Requirements

### Requirement: Domain and application layers are free of HTTP transport types
Hexagon domain and application classes SHALL NOT depend on the JAX-RS API or on the problem-details library. HTTP status codes, responses and problem documents are inbound-adapter concerns. An ArchUnit test SHALL enforce this.

#### Scenario: Domain class references JAX-RS
- **WHEN** a hexagon domain class depends on a JAX-RS type
- **THEN** the architecture test fails

#### Scenario: Application class references the problem-details library
- **WHEN** a hexagon application class depends on a type of the problem-details library
- **THEN** the architecture test fails
