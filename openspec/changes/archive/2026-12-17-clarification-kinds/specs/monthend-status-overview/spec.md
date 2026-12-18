# Spec Delta

## MODIFIED Requirements

### Requirement: Status overview includes all clarifications related to the actor's scope for that month
The system SHALL include all clarifications and info notes related to the actor's visible scope in the month-end status overview, regardless of status:

- **Employee capacity**: all clarifications where the actor is the subject employee for that month.
- **Controlling capacity**: all clarifications for projects the actor leads for that month (same project scope as the task query of that capacity).

Each overview entry SHALL contain: clarification identity, project, kind, a nested subject employee reference, a nested creator reference, status (absent for info notes), text, the capability flags, and, when `DONE`, resolution note, a nested resolver reference, and resolved timestamp.

`canResolve` SHALL be `true` if and only if the clarification is of kind `CLARIFICATION`, is open, and the requesting actor is an involved party. `canResolve` SHALL be `false` for `DONE` clarifications and for info notes. `canResolve` SHALL NOT depend on the requested capacity.

#### Scenario: Employee overview includes their open clarifications
- **WHEN** an actor requests their month-end status overview in the employee capacity for a month in which they have open clarifications as subject employee
- **THEN** the overview includes those clarifications with status `OPEN`

#### Scenario: Employee overview includes resolved clarifications
- **WHEN** an actor requests their month-end status overview in the employee capacity for a month in which some of their clarifications have been resolved
- **THEN** the overview includes those clarifications with status `DONE` and populated resolution fields

#### Scenario: canResolve reflects whether the actor can resolve each clarification
- **WHEN** the actor requests their overview in the employee capacity and has an open lead-created clarification scoped to them
- **THEN** that clarification item has `canResolve` set to `true`
- **WHEN** the actor requests their overview in the employee capacity and has an open clarification they created themselves
- **THEN** that clarification item has `canResolve` set to `true`

#### Scenario: canResolve is false for done clarifications
- **WHEN** the overview contains a `DONE` clarification
- **THEN** that clarification item has `canResolve` set to `false`

#### Scenario: Info notes appear without status and cannot be resolved
- **WHEN** the overview contains an info note
- **THEN** its entry has kind `INFO`, no status and `canResolve` set to `false`

#### Scenario: Lead overview includes all clarifications for their projects
- **WHEN** a project lead requests their month-end status overview in the controlling capacity for a month
- **THEN** the overview includes all clarifications (`OPEN` and `DONE`) and info notes for all projects the lead leads that month

#### Scenario: Lead can resolve employee-created clarifications they are eligible for
- **WHEN** the overview in the controlling capacity contains an open employee-created clarification of kind `CLARIFICATION` for a project the lead leads
- **THEN** that clarification item has `canResolve` set to `true`

#### Scenario: Clarification flags are the same in both capacities
- **WHEN** a clarification appears in an actor's overview in both the employee and the controlling capacity
- **THEN** its `canResolve`, `canEditText`, and `canDelete` values are identical in both overviews

#### Scenario: Overview clarification items include resolution details for done clarifications
- **WHEN** a `DONE` clarification appears in the overview
- **THEN** the clarification item includes the resolver identity, resolution timestamp, and optional resolution note

#### Scenario: Overview clarification items expose nested user references
- **WHEN** a clarification appears in the overview
- **THEN** the clarification item includes nested user reference objects for the subject employee and creator
