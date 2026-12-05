## MODIFIED Requirements

### Requirement: Layer dependency direction is enforced by ArchUnit
The application code SHALL enforce the following dependency directions via ArchUnit tests. The domain layer is the innermost ring and MAY NOT depend on any outer layer. The application layer MAY NOT depend on the adapter layer. Adapters on the inbound and outbound sides MUST NOT depend on each other.

#### Scenario: Domain does not depend on the application layer
- **WHEN** any class resides in a topic's domain layer
- **THEN** it SHALL NOT import or reference any class of an application layer

#### Scenario: Domain does not depend on the adapter layer
- **WHEN** any class resides in a topic's domain layer
- **THEN** it SHALL NOT import or reference any class of an adapter layer

#### Scenario: Application does not depend on the adapter layer
- **WHEN** any class resides in a topic's application layer
- **THEN** it SHALL NOT import or reference any class of an adapter layer

#### Scenario: Inbound adapter does not depend on outbound adapter
- **WHEN** any class is an inbound adapter
- **THEN** it SHALL NOT import or reference any outbound adapter class

#### Scenario: Outbound adapter does not depend on inbound adapter
- **WHEN** any class is an outbound adapter
- **THEN** it SHALL NOT import or reference any inbound adapter class

### Requirement: Domain models are immutable records or enums
All domain model types that are not enums SHALL be Java records. This enforces immutability and prevents regular mutable classes from being introduced as domain models.

#### Scenario: Domain model is a record
- **WHEN** a non-enum type is a domain model
- **THEN** it SHALL be a Java record (extend `java.lang.Record`)

#### Scenario: Domain model enum is permitted
- **WHEN** an enum type is a domain model
- **THEN** it SHALL be permitted without the record constraint

### Requirement: Inbound ports are interfaces ending with UseCase
All interfaces among a topic's inbound ports SHALL have their simple name ending with `UseCase`. Non-interface types (result records co-located with use case contracts) SHALL be Java records.

#### Scenario: UseCase interface follows naming convention
- **WHEN** an interface is an inbound port
- **THEN** its simple name SHALL end with `UseCase`

#### Scenario: Non-interface in inbound port package is a record
- **WHEN** a non-interface type is declared alongside the inbound ports
- **THEN** it SHALL be a Java record

### Requirement: Outbound ports are interfaces
All outbound port types, whether declared by the domain or the application layer, SHALL be interfaces. Concrete implementations are adapter concerns and MUST NOT be declared alongside the ports.

#### Scenario: Outbound port is an interface
- **WHEN** any type is declared as an outbound port
- **THEN** it SHALL be an interface

### Requirement: Application services follow naming and CDI conventions
Application-layer classes that implement a `*UseCase` interface SHALL have their simple name ending with `Service` and SHALL be annotated with `@ApplicationScoped`.

#### Scenario: UseCase implementation ends with Service
- **WHEN** an application-layer class implements an interface whose name ends with `UseCase`
- **THEN** the class simple name SHALL end with `Service`

#### Scenario: UseCase implementation is ApplicationScoped
- **WHEN** an application-layer class implements an interface whose name ends with `UseCase`
- **THEN** the class SHALL be annotated with `@ApplicationScoped`

### Requirement: MapStruct mappers are confined to adapter packages
Types annotated with `@Mapper` SHALL reside exclusively in an adapter layer. MapStruct mappers are infrastructure adapters and MUST NOT live in the application or domain layers.

#### Scenario: MapStruct mapper is in adapter package
- **WHEN** a type is annotated with `@Mapper`
- **THEN** it SHALL reside in an adapter layer

### Requirement: Use case ports declare a single execute method
Every inbound port interface SHALL declare exactly one method, named `execute`. It SHALL NOT declare overloads, default methods or static methods. A use case represents one intent. A second intent becomes its own use case.

#### Scenario: Use case interface declares only execute
- **WHEN** an interface is an inbound port
- **THEN** it SHALL declare exactly one method
- **AND** that method SHALL be named `execute`

#### Scenario: Overload or default method is rejected
- **WHEN** an inbound port interface declares a second method, an overload of `execute`, a default method or a static method
- **THEN** the architecture test SHALL fail

## ADDED Requirements

### Requirement: Domain models are free of persistence annotations
Domain model types SHALL NOT be annotated with any JPA annotation. Persistence annotations are adapter concerns and MUST NOT leak into the domain layer.

#### Scenario: Domain model has no JPA annotation
- **WHEN** a type is a domain model
- **THEN** it SHALL NOT be annotated with any JPA annotation

### Requirement: JPA entities live only in outbound adapters
Classes annotated with `@Entity` SHALL reside exclusively in an outbound adapter and SHALL have their simple name ending with `Entity`.

#### Scenario: @Entity class is an outbound adapter class
- **WHEN** a class is annotated with `@Entity`
- **THEN** it SHALL reside in an outbound adapter

#### Scenario: @Entity class ends with Entity
- **WHEN** an outbound adapter class is annotated with `@Entity`
- **THEN** its simple name SHALL end with `Entity`

### Requirement: Panache repositories live only in outbound adapters
Classes that extend `PanacheRepository` SHALL reside exclusively in an outbound adapter. Panache is an infrastructure concern and MUST NOT appear in the domain or application layers.

#### Scenario: PanacheRepository subclass is an outbound adapter class
- **WHEN** a class extends `PanacheRepository`
- **THEN** it SHALL reside in an outbound adapter

### Requirement: Only the shared outbound adapter talks to third-party systems
The application SHALL reach ZEP, Personio and mail servers only from the shared outbound adapter. No other class SHALL depend on the generated ZEP SOAP types, the Jakarta Mail API, the Quarkus mailer or the Google API clients. An ArchUnit test SHALL enforce this.

#### Scenario: Topic adapter uses ZEP SOAP types
- **WHEN** a class outside the shared outbound adapter depends on the generated ZEP SOAP types
- **THEN** the architecture test fails

#### Scenario: Topic adapter sends mail directly
- **WHEN** a class outside the shared outbound adapter depends on the Jakarta Mail API or the Quarkus mailer
- **THEN** the architecture test fails

#### Scenario: Shared adapter implements a topic's port
- **WHEN** a class in the shared outbound adapter implements a ZEP, Personio or mail port declared by a topic
- **THEN** the architecture test passes

## REMOVED Requirements

### Requirement: Domain models do not carry JPA annotations
**Reason**: Its scenario titles named packages or legacy code; restated without them as "Domain models are free of persistence annotations".
**Migration**: None; the rule is unchanged and continues under the new requirement.

### Requirement: JPA entities are confined to the outbound adapter layer
**Reason**: Its scenario titles named packages or legacy code; restated without them as "JPA entities live only in outbound adapters".
**Migration**: None; the rule is unchanged and continues under the new requirement.

### Requirement: Panache repositories are confined to the outbound adapter layer
**Reason**: Its scenario titles named packages or legacy code; restated without them as "Panache repositories live only in outbound adapters".
**Migration**: None; the rule is unchanged and continues under the new requirement.

### Requirement: Third-party systems are reached only from the shared outbound adapter
**Reason**: Its scenario titles named packages or legacy code; restated without them as "Only the shared outbound adapter talks to third-party systems".
**Migration**: None; the rule is unchanged and continues under the new requirement.
