# Month-End Clarifications

## Purpose

Defines the `MonthEndClarification` aggregate for user-created month-end follow-up subtasks, including visibility, editability, resolution, and their independence from generated `MonthEndTask` obligations.

## Requirements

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

### Requirement: Clarifications preserve month-end lead eligibility at creation time
The system SHALL snapshot the eligible project leads of a clarification when it is created. Employee-created clarifications SHALL be resolvable by any lead in that snapshot. Lead-created clarifications SHALL remain visible and editable to the leads in that snapshot while open.

#### Scenario: Employee-created clarification captures all eligible leads
- **WHEN** the subject employee creates a clarification and the project has multiple eligible leads in that month-end context
- **THEN** the clarification stores that lead set as its eligible project lead snapshot

#### Scenario: Lead assignment changes do not alter an open clarification
- **WHEN** project lead assignments change after a clarification has already been created
- **THEN** the open clarification keeps its original eligible project lead snapshot

### Requirement: Clarification creation and visibility follow involved-party rules
The system SHALL allow a clarification to be created only by an involved party. The involved parties of a clarification are: the subject employee (if present) and all eligible project leads. A clarification SHALL be visible to all involved parties.

#### Scenario: Employee-created clarification is visible to subject employee and all leads
- **WHEN** the subject employee creates a clarification for a project in their month-end project context
- **THEN** the clarification is visible to that employee
- **THEN** the clarification is visible to every eligible project lead in the clarification's lead snapshot

#### Scenario: Lead-created clarification for employee is visible to subject employee and all leads
- **WHEN** an eligible project lead creates a clarification for a project employee in that month-end context
- **THEN** the clarification is visible to the subject employee
- **THEN** the clarification is visible to every eligible project lead in the clarification's lead snapshot

#### Scenario: Project-level clarification is visible to eligible leads only
- **WHEN** a lead creates a project-level clarification with no subject employee
- **THEN** the clarification is visible to every eligible project lead in the clarification's lead snapshot
- **THEN** no subject employee has visibility because none exists

#### Scenario: Ineligible actor cannot create a clarification
- **WHEN** a user who is not an involved party attempts to create a clarification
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

### Requirement: The system actor can create clarifications on behalf of absent employees
The system SHALL provide a `MonthEndClarification.createBySystem()` factory method that creates a clarification with `createdBy` set to `SystemActor.USER_ID`, bypassing the creator rule that normally requires the creator to be the subject employee or an eligible project lead.

#### Scenario: System-created clarification is initialised as open with SystemActor as creator
- **WHEN** `MonthEndClarification.createBySystem()` is called with a valid project, subject employee, eligible leads, and text
- **THEN** a `MonthEndClarification` is created with status `OPEN`
- **THEN** `createdBy` equals `SystemActor.USER_ID`
- **THEN** `sourceSystem` is `MEGA`

### Requirement: Domain service resolves project-level context for lead-only clarification creation
The system SHALL provide a domain service `MonthEndProjectContextService` in `monthend.domain.services` that validates and assembles the context required for creating a project-level clarification (no subject employee). The service SHALL verify that the project is active for the given month and return a `MonthEndProjectContext` containing the project snapshot and the set of lead IDs that are active for that month. It SHALL NOT validate any subject employee or project assignment.

#### Scenario: Valid project context assembled successfully
- **WHEN** `MonthEndProjectContextService.resolve(month, projectId)` is called with a project active in that month
- **THEN** the service returns a `MonthEndProjectContext` containing the matching project snapshot and the filtered set of active lead IDs

#### Scenario: Unknown or inactive project raises error
- **WHEN** no project matching `projectId` is active in the given month
- **THEN** the service throws `MonthEndProjectContextNotFoundException`

#### Scenario: Inactive lead is excluded from project context
- **WHEN** a project's leads set contains a UserId that has no matching active user for the given month
- **THEN** that UserId is absent from `MonthEndProjectContext.eligibleProjectLeadIds()`

### Requirement: Clarifications do not block generated month-end task completion
The system SHALL treat clarification subtasks as independent from the generated `MonthEndTask` obligations in the same month-end context.

#### Scenario: Generated task can complete while clarification remains open
- **WHEN** a generated month-end task is completed for a project employee that still has an open clarification
- **THEN** the generated task completes successfully
- **THEN** the clarification remains open until it is resolved through the clarification flow

### Requirement: Clarification overview query is scoped by capacity
The system SHALL provide a repository query that returns all clarifications in a capacity scope for a given month, regardless of clarification status:

- **Employee capacity scope**: all `MonthEndClarification` records where the actor is the `subjectEmployeeId` for that month, including both `OPEN` and `DONE`.
- **Controlling capacity scope**: all `MonthEndClarification` records for projects the actor leads for that month, including both `OPEN` and `DONE`.

#### Scenario: Employee capacity scope returns open and done clarifications
- **WHEN** clarifications are queried in the employee capacity scope for an actor who has both open and done clarifications as subject employee in that month
- **THEN** both open and done clarifications are returned

#### Scenario: Employee capacity scope excludes clarifications from other months
- **WHEN** clarifications are queried in the employee capacity scope for a given month
- **THEN** clarifications from other months are not returned

#### Scenario: Controlling capacity scope returns clarifications for all led projects
- **WHEN** clarifications are queried in the controlling capacity scope for a lead who leads multiple projects
- **THEN** clarifications for all those projects are returned, regardless of status

#### Scenario: Controlling capacity scope excludes clarifications from projects the lead does not lead
- **WHEN** clarifications are queried in the controlling capacity scope
- **THEN** clarifications from projects where the lead has no eligible-actor role are not returned

### Requirement: ZEP mail processing failures fire a domain event
The system SHALL define `ZepMailProcessingFailedEvent` as a month-end domain event. The event SHALL carry the creator `UserId` (optional, populated when the creator could be resolved), creator email (optional), error message, and raw mail content (subject + HTML body). The event SHALL be a Java record.

`CreateClarificationFromZepMailService` SHALL fire this event via CDI whenever a ZEP mail cannot be parsed or its processing raises an exception.

#### Scenario: Parse failure fires ZepMailProcessingFailedEvent
- **WHEN** `CreateClarificationFromZepMailService` processes a message that `ZepMailMessageParser` cannot parse
- **THEN** a `ZepMailProcessingFailedEvent` is fired via CDI carrying the error message and raw mail content

#### Scenario: Processing exception fires ZepMailProcessingFailedEvent with creator context
- **WHEN** an exception occurs after the creator user has been resolved
- **THEN** a `ZepMailProcessingFailedEvent` is fired carrying the resolved creator UserId and email alongside the error details

### Requirement: Notification reports ZEP mail processing failures to the creator
Notification SHALL observe the ZEP mail processing failure event and send the `ZEP_CLARIFICATION_PROCESSING_ERROR` mail to the creator when a creator email is present.

#### Scenario: ZEP mail processing failure is reported to the creator
- **WHEN** a `ZepMailProcessingFailedEvent` is fired
- **THEN** notification sends a `ZEP_CLARIFICATION_PROCESSING_ERROR` mail to the creator if a creator email is present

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
