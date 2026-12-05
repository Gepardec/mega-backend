## ADDED Requirements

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
