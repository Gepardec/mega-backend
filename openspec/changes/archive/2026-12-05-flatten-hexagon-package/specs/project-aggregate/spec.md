## MODIFIED Requirements

### Requirement: Project is decoupled from Quarkus and JPA infrastructure
The `Project` aggregate and its supporting value objects (`ZepProjectProfile`) SHALL NOT import or depend on any Quarkus, CDI, or JPA annotations. `ProjectId` is a shared kernel type.

#### Scenario: Project class has no framework imports
- **WHEN** `Project.java` is compiled
- **THEN** it depends only on the project topic's own domain types, the shared kernel, `java.*`, and standard libraries
