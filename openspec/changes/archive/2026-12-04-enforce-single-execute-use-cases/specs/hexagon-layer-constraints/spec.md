# Spec Delta

## ADDED Requirements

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
