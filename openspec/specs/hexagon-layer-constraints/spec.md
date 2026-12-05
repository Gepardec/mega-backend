# Hexagon Layer Constraints

## Purpose

Defines the architectural guardrails that keep `com.gepardec.mega.hexagon` aligned with hexagonal layering, domain purity, port conventions, and adapter placement. These rules are enforced by ArchUnit tests so structural violations fail fast during development.

## Requirements

### Requirement: Layer dependency direction is enforced by ArchUnit
The hexagon package SHALL enforce the following dependency directions via ArchUnit tests. The domain layer is the innermost ring and MAY NOT depend on any outer layer. The application layer MAY NOT depend on the adapter layer. Adapters on the inbound and outbound sides MUST NOT depend on each other.

#### Scenario: Domain does not depend on the application layer
- **WHEN** any class resides in `..hexagon..domain..`
- **THEN** it SHALL NOT import or reference any class residing in `..hexagon..application..`

#### Scenario: Domain does not depend on the adapter layer
- **WHEN** any class resides in `..hexagon..domain..`
- **THEN** it SHALL NOT import or reference any class residing in `..hexagon..adapter..`

#### Scenario: Application does not depend on the adapter layer
- **WHEN** any class resides in `..hexagon..application..`
- **THEN** it SHALL NOT import or reference any class residing in `..hexagon..adapter..`

#### Scenario: Inbound adapter does not depend on outbound adapter
- **WHEN** any class resides in `..hexagon..adapter..inbound..`
- **THEN** it SHALL NOT import or reference any class residing in `..hexagon..adapter..outbound..`

#### Scenario: Outbound adapter does not depend on inbound adapter
- **WHEN** any class resides in `..hexagon..adapter..outbound..`
- **THEN** it SHALL NOT import or reference any class residing in `..hexagon..adapter..inbound..`

### Requirement: Domain models are immutable records or enums
All types residing in `..hexagon..domain..model..` that are not enums SHALL be Java records. This enforces immutability and prevents regular mutable classes from being introduced as domain models.

#### Scenario: Domain model is a record
- **WHEN** a non-enum type resides in `..hexagon..domain..model..`
- **THEN** it SHALL be a Java record (extend `java.lang.Record`)

#### Scenario: Domain model enum is permitted
- **WHEN** an enum type resides in `..hexagon..domain..model..`
- **THEN** it SHALL be permitted without the record constraint

### Requirement: Domain models do not carry JPA annotations
Types residing in `..hexagon..domain..model..` SHALL NOT be annotated with any annotation from the `jakarta.persistence` package. Persistence annotations are adapter concerns and MUST NOT leak into the domain layer.

#### Scenario: Domain model has no jakarta.persistence annotation
- **WHEN** a type resides in `..hexagon..domain..model..`
- **THEN** it SHALL NOT be annotated with any annotation whose type resides in `jakarta.persistence..`

### Requirement: Inbound ports are interfaces ending with UseCase
All types in `..hexagon..application..port..inbound..` that are interfaces SHALL have their simple name ending with `UseCase`. Non-interface types (result records co-located with use case contracts) SHALL be Java records.

#### Scenario: UseCase interface follows naming convention
- **WHEN** an interface resides in `..hexagon..application..port..inbound..`
- **THEN** its simple name SHALL end with `UseCase`

#### Scenario: Non-interface in inbound port package is a record
- **WHEN** a non-interface type resides in `..hexagon..application..port..inbound..`
- **THEN** it SHALL be a Java record

### Requirement: Outbound ports are interfaces
All types residing in `..hexagon..domain..port..outbound..` SHALL be interfaces. Concrete implementations are adapter concerns and MUST NOT reside in the domain port package.

#### Scenario: Outbound port is an interface
- **WHEN** any type resides in `..hexagon..domain..port..outbound..`
- **THEN** it SHALL be an interface

### Requirement: Application services follow naming and CDI conventions
Classes in `..hexagon..application..` that implement a `*UseCase` interface SHALL have their simple name ending with `Service` and SHALL be annotated with `@ApplicationScoped`.

#### Scenario: UseCase implementation ends with Service
- **WHEN** a class in `..hexagon..application..` implements an interface whose name ends with `UseCase`
- **THEN** the class simple name SHALL end with `Service`

#### Scenario: UseCase implementation is ApplicationScoped
- **WHEN** a class in `..hexagon..application..` implements an interface whose name ends with `UseCase`
- **THEN** the class SHALL be annotated with `@ApplicationScoped`

### Requirement: JPA entities are confined to the outbound adapter layer
Classes annotated with `@Entity` in `..hexagon..` SHALL reside exclusively in `..hexagon..adapter..outbound..` and SHALL have their simple name ending with `Entity`.

#### Scenario: @Entity class is in adapter/outbound
- **WHEN** a class in `..hexagon..` is annotated with `@Entity`
- **THEN** it SHALL reside in `..hexagon..adapter..outbound..`

#### Scenario: @Entity class ends with Entity
- **WHEN** a class in `..hexagon..adapter..outbound..` is annotated with `@Entity`
- **THEN** its simple name SHALL end with `Entity`

### Requirement: Panache repositories are confined to the outbound adapter layer
Classes that extend `PanacheRepository` in `..hexagon..` SHALL reside exclusively in `..hexagon..adapter..outbound..`. Panache is an infrastructure concern and MUST NOT appear in the domain or application layers.

#### Scenario: PanacheRepository subclass is in adapter/outbound
- **WHEN** a class in `..hexagon..` extends `PanacheRepository`
- **THEN** it SHALL reside in `..hexagon..adapter..outbound..`

### Requirement: MapStruct mappers are confined to adapter packages
Types in `..hexagon..` annotated with `@Mapper` SHALL reside exclusively in `..hexagon..adapter..`. MapStruct mappers are infrastructure adapters and MUST NOT live in application or domain packages.

#### Scenario: MapStruct mapper is in adapter package
- **WHEN** a type in `..hexagon..` is annotated with `@Mapper`
- **THEN** it SHALL reside in `..hexagon..adapter..`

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

### Requirement: Use case ports declare a single execute method
Every interface in `..hexagon..application..port..inbound..` SHALL declare exactly one method, named `execute`. It SHALL NOT declare overloads, default methods or static methods. A use case represents one intent. A second intent becomes its own use case.

#### Scenario: Use case interface declares only execute
- **WHEN** an interface resides in `..hexagon..application..port..inbound..`
- **THEN** it SHALL declare exactly one method
- **AND** that method SHALL be named `execute`

#### Scenario: Overload or default method is rejected
- **WHEN** an interface in `..hexagon..application..port..inbound..` declares a second method, an overload of `execute`, a default method or a static method
- **THEN** the architecture test SHALL fail

### Requirement: Use case implementations expose only execute
Every class that implements a `*UseCase` interface SHALL have `execute` as its only public method. Constructors and compiler-generated bridge or synthetic methods are exempt.

#### Scenario: Service exposes only execute
- **WHEN** a class implements an interface whose name ends with `UseCase`
- **THEN** its only public non-constructor, non-synthetic method SHALL be named `execute`

#### Scenario: Additional public method is rejected
- **WHEN** a class implementing a `*UseCase` interface declares another public method
- **THEN** the architecture test SHALL fail

### Requirement: Domain and application layers are free of HTTP transport types
Hexagon domain and application classes SHALL NOT depend on the JAX-RS API or on the problem-details library. HTTP status codes, responses and problem documents are inbound-adapter concerns. An ArchUnit test SHALL enforce this.

#### Scenario: Domain class references JAX-RS
- **WHEN** a hexagon domain class depends on a JAX-RS type
- **THEN** the architecture test fails

#### Scenario: Application class references the problem-details library
- **WHEN** a hexagon application class depends on a type of the problem-details library
- **THEN** the architecture test fails
