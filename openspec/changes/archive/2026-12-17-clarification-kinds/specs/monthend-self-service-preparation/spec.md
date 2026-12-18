# Spec Delta

## MODIFIED Requirements

### Requirement: Self-service preparation creates a mandatory clarification for each newly prepared project context
The system SHALL require the subject employee to provide a non-blank clarification text when submitting a preparation request. For each project context in which new tasks are created, the system SHALL create one employee-created info note in that month, project, and subject employee context using the standard clarification rules, with the provided text applied to each note.

#### Scenario: Employee prepares multiple project contexts with clarification text
- **WHEN** the subject employee prepares a month in which they are assigned to multiple projects, all of which are unprepared
- **THEN** the system creates one info note per project context, each containing the provided clarification text
- **THEN** each note is visible to the eligible project leads of the respective project

#### Scenario: Clarification is not created for skipped project contexts
- **WHEN** the subject employee prepares a month for which some projects are already prepared
- **THEN** the system creates a clarification only for project contexts where new tasks were also created in the same operation
