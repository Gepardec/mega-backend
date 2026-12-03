## MODIFIED Requirements

### Requirement: Lead usernames are resolved to UserId references
The system SHALL resolve each ZEP username to the `UserId` of the stored user with that ZEP username. If no stored user has that username, the username SHALL be silently skipped. Project lead sync SHALL proceed for the remaining leads.

#### Scenario: Known username is resolved to UserId
- **WHEN** a stored user has the lead's ZEP username
- **THEN** that user's UserId is included in the project's leads set

#### Scenario: Unknown username is skipped silently
- **WHEN** no stored user has the lead's ZEP username
- **THEN** that username is skipped
- **THEN** project lead sync continues for the remaining leads and projects
- **THEN** no exception is thrown
