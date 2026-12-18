# Spec Delta

## ADDED Requirements

### Requirement: Clarifications have a kind
Every clarification SHALL have exactly one kind: `INFO`, a note kept for the record that nobody has to act on, or `CLARIFICATION`, a matter the other involved parties are expected to act on. The kind SHALL be fixed at creation and SHALL NOT change afterwards.

#### Scenario: Caller chooses the kind on creation
- **WHEN** an involved party creates a clarification and states the kind `CLARIFICATION`
- **THEN** the clarification is stored with kind `CLARIFICATION`

#### Scenario: Kind cannot be changed later
- **WHEN** the creator edits the text of an existing clarification
- **THEN** its kind stays as it was created

### Requirement: The kind defaults by who writes about whom
When the caller does not state a kind, the system SHALL use `INFO` if the creator is the subject employee and `CLARIFICATION` if the creator is a project lead, both for an employee and at project level. Clarifications created from ZEP mails and by the system actor SHALL always be `CLARIFICATION`.

#### Scenario: Employee note defaults to info
- **WHEN** the subject employee creates a clarification without stating a kind
- **THEN** the clarification has kind `INFO`

#### Scenario: Lead note for an employee defaults to clarification
- **WHEN** an eligible project lead creates a clarification for a project employee without stating a kind
- **THEN** the clarification has kind `CLARIFICATION`

#### Scenario: Lead project-level note defaults to clarification
- **WHEN** an eligible project lead creates a project-level clarification without stating a kind
- **THEN** the clarification has kind `CLARIFICATION`

#### Scenario: ZEP-sourced clarification is always a clarification
- **WHEN** a clarification is created from a ZEP mail
- **THEN** it has kind `CLARIFICATION`

#### Scenario: System-created clarification is always a clarification
- **WHEN** the system actor creates a clarification for an absent employee
- **THEN** it has kind `CLARIFICATION`

### Requirement: Info notes have no resolution lifecycle
An `INFO` clarification SHALL have no status and SHALL never carry a resolver, resolution timestamp or resolution note. It SHALL NOT be resolvable by anyone. It SHALL NOT count as open.

#### Scenario: Info note is created without status
- **WHEN** the subject employee creates an info note
- **THEN** the note has no status and no resolution data

#### Scenario: Info note cannot be resolved
- **WHEN** any actor attempts to resolve an info note
- **THEN** the system rejects the resolution attempt

### Requirement: Open clarifications are resolved by any involved party
The system SHALL allow any involved party, including the creator, to resolve an open clarification of kind `CLARIFICATION`. This SHALL include system-created clarifications, which the subject employee and every eligible lead may resolve. The system actor SHALL NOT resolve clarifications. Resolution SHALL set the status to `DONE`, store the resolver and resolution time, and MAY store a resolution note.

#### Scenario: Eligible lead resolves an employee-created clarification
- **WHEN** an eligible project lead resolves an open clarification created by the subject employee
- **THEN** the clarification status becomes `DONE`
- **THEN** the resolver and resolution time are stored

#### Scenario: Employee resolves a lead-created clarification with a note
- **WHEN** the subject employee resolves an open lead-created clarification and provides a resolution note
- **THEN** the clarification status becomes `DONE`
- **THEN** the resolution note is stored with the clarification

#### Scenario: Another lead resolves a project-level clarification
- **WHEN** an eligible project lead who is not the creating lead resolves an open project-level clarification
- **THEN** the clarification status becomes `DONE`

#### Scenario: Creator resolves their own clarification
- **WHEN** the creator of an open clarification resolves it
- **THEN** the clarification status becomes `DONE`
- **THEN** the creator is stored as resolver

#### Scenario: Subject employee resolves a system-created clarification
- **WHEN** the subject employee resolves an open clarification created by the system actor
- **THEN** the clarification status becomes `DONE`

#### Scenario: Ineligible actor cannot resolve a clarification
- **WHEN** a user that is not an involved party attempts to resolve the clarification
- **THEN** the system rejects the resolution attempt

### Requirement: Clarification creation, resolution and deletion fire domain events
The system SHALL fire a domain event whenever a clarification is created, it is resolved, or it is deleted. Every clarification event SHALL carry the clarification itself, including its identity, source system, kind, creator, optional subject employee, month, project, eligible project lead snapshot and text. The deletion event SHALL carry the clarification as it was before deletion. Events SHALL be fired after the change has been persisted.

#### Scenario: Clarification creation fires ClarificationCreatedEvent
- **WHEN** a clarification is created through the clarification creation endpoint or from a ZEP mail
- **THEN** a creation event is fired carrying the new clarification

#### Scenario: Clarification completion fires ClarificationCompletedEvent
- **WHEN** a clarification is resolved
- **THEN** a resolution event is fired carrying the resolved clarification, with its resolver and resolution note, if any

#### Scenario: Clarification deletion fires ClarificationDeletedEvent
- **WHEN** a clarification is deleted
- **THEN** a deletion event is fired carrying the clarification as it was before deletion

#### Scenario: ZEP mail processing failure fires ZepMailProcessingFailedEvent
- **WHEN** a ZEP mail cannot be processed
- **THEN** a ZEP mail processing failure event is fired (see the ZEP mail processing failure requirement for the full contract)

## MODIFIED Requirements

### Requirement: Month-end clarifications model user-created follow-up subtasks
The system SHALL represent each month-end clarification as a `MonthEndClarification` scoped to one month and one project. A clarification SHALL store its kind, its creator (`createdBy`), an optional subject employee (`subjectEmployeeId`), clarification text, eligible project lead snapshot, `createdAt` and `lastModifiedAt`. A clarification of kind `CLARIFICATION` SHALL additionally store open or done status, optional resolution note, optional resolver and optional `resolvedAt`; an `INFO` clarification SHALL store none of these. When `subjectEmployeeId` is absent the clarification is project-level and the creator MUST be an eligible project lead.

Clarification display enrichment — resolving user identifiers to display references and evaluating actor-specific capability flags — is NOT a domain or application concern. The `MonthEndStatusOverview` aggregate SHALL hold `List<MonthEndClarification>` and SHALL NOT hold a pre-enriched presentation model. No domain or application class SHALL build or hold a `MonthEndOverviewClarificationItem` or equivalent presentation-layer view of a clarification.

#### Scenario: Employee-created clarification is initialized as open
- **WHEN** the subject employee creates a clarification of kind `CLARIFICATION` for a project in a month-end context
- **THEN** the system creates one `MonthEndClarification` for that month, project, and subject employee
- **THEN** the clarification status is `OPEN`
- **THEN** `createdBy`, `createdAt`, and `lastModifiedAt` are populated

#### Scenario: Lead-created clarification for subject employee is initialized as open
- **WHEN** an eligible project lead creates a clarification of kind `CLARIFICATION` for a project employee in a month-end context
- **THEN** the system creates one `MonthEndClarification` for that month, project, and subject employee
- **THEN** the clarification status is `OPEN`
- **THEN** the clarification stores the creating lead as `createdBy`

#### Scenario: Lead-created project-level clarification is initialized as open
- **WHEN** an eligible project lead creates a clarification of kind `CLARIFICATION` with no subject employee
- **THEN** the system creates one `MonthEndClarification` for that month and project with `subjectEmployeeId` absent
- **THEN** the clarification status is `OPEN`
- **THEN** `createdBy`, `createdAt`, and `lastModifiedAt` are populated

#### Scenario: Project-level clarification cannot be created by a non-lead
- **WHEN** a user who is not an eligible project lead attempts to create a project-level clarification (no subject employee)
- **THEN** the system rejects the creation attempt

### Requirement: Open clarification text is editable only by the creator
The system SHALL allow edits to the main clarification text only by the actor who created the clarification (`createdBy`): for kind `CLARIFICATION` only while it is `OPEN`, for kind `INFO` at any time. All other involved parties SHALL be rejected when attempting to edit. Clarifications with `sourceSystem = ZEP` SHALL never be editable, regardless of actor or status.

#### Scenario: Creator edits their open clarification
- **WHEN** the creator edits the text of their own open clarification
- **THEN** the clarification text is updated
- **THEN** `lastModifiedAt` is updated

#### Scenario: Creator edits their info note
- **WHEN** the creator edits the text of their own info note
- **THEN** the note text is updated
- **THEN** `lastModifiedAt` is updated

#### Scenario: Non-creator involved party cannot edit clarification text
- **WHEN** an involved party who is not the creator attempts to edit the text of an open clarification or an info note
- **THEN** the system rejects the edit attempt

#### Scenario: Done clarification text cannot be edited
- **WHEN** any actor attempts to edit the text of a clarification with status `DONE`
- **THEN** the system rejects the edit attempt

#### Scenario: ZEP-sourced clarification text cannot be edited
- **WHEN** any actor attempts to edit the text of a clarification with `sourceSystem = ZEP`
- **THEN** the system rejects the edit attempt

### Requirement: Clarification creator may permanently delete an open clarification
The system SHALL allow the creator of a clarification to permanently remove it from the database while it is `OPEN`, or at any time if it is an `INFO` note, provided the clarification was NOT created by the system actor (`SystemActor.USER_ID`). Deletion of a `DONE` clarification SHALL be rejected. Deletion of a system-created clarification SHALL be rejected regardless of status. No other actor SHALL be permitted to delete a clarification. Deletion SHALL be a hard delete with no audit trail retained.

#### Scenario: Creator deletes their open clarification
- **WHEN** the creator requests deletion of their own open clarification
- **THEN** the clarification is permanently removed from the database

#### Scenario: Creator deletes their info note
- **WHEN** the creator requests deletion of their own info note
- **THEN** the note is permanently removed from the database

#### Scenario: Creator cannot delete their done clarification
- **WHEN** the creator requests deletion of their own done clarification
- **THEN** the system rejects the deletion attempt

#### Scenario: Non-creator cannot delete a clarification
- **WHEN** an involved party who is not the creator requests deletion of a clarification
- **THEN** the system rejects the deletion attempt

#### Scenario: System-created clarification cannot be deleted by the subject employee
- **WHEN** the subject employee attempts to delete a clarification whose `createdBy` is `SystemActor.USER_ID`
- **THEN** the system rejects the deletion attempt

## REMOVED Requirements

### Requirement: Clarifications are resolved by any involved party except the creator
**Reason**: The creator may now resolve their own clarification, so informational notes no longer have to be deleted to be closed.
**Migration**: Replaced by "Open clarifications are resolved by any involved party".

### Requirement: System-created clarifications are resolvable only by eligible project leads
**Reason**: The subject employee may also resolve a system-created clarification about their own absence.
**Migration**: Covered by "Open clarifications are resolved by any involved party"; the system actor itself still cannot resolve.

### Requirement: Clarification state changes fire domain events
**Reason**: Text edits no longer fire an event; nothing observes them. Replaced by "Clarification creation, resolution and deletion fire domain events".
**Migration**: None; creation, resolution and deletion events are unchanged.
