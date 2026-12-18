# Spec Delta

## ADDED Requirements

### Requirement: Clarification creation endpoint accepts an optional kind
`POST /monthend/clarifications` SHALL accept an optional kind (`INFO` or `CLARIFICATION`). When the kind is omitted the domain default applies. The endpoint SHALL require at least the employee role, as before, and SHALL return the created clarification with its kind.

#### Scenario: Employee creates a clarification that needs action
- **WHEN** an authenticated employee creates a clarification about themselves with kind `CLARIFICATION`
- **THEN** the API returns the created clarification with kind `CLARIFICATION` and status `OPEN`

#### Scenario: Employee creates a note without a kind
- **WHEN** an authenticated employee creates a clarification about themselves without a kind
- **THEN** the API returns the created clarification with kind `INFO` and no status

#### Scenario: Unknown kind is rejected
- **WHEN** a caller sends a kind other than `INFO` or `CLARIFICATION`
- **THEN** the API rejects the request with 400 Bad Request

## MODIFIED Requirements

### Requirement: Shared monthend endpoints expose monthend actions
The system SHALL provide shared monthend REST endpoints that allow authenticated employee or project-lead actors to complete monthend tasks, edit clarification text when they are the creator, resolve open clarifications when they are an involved party, and delete their own open clarifications and info notes.

#### Scenario: Eligible actor completes a monthend task
- **WHEN** an authenticated eligible actor submits a task completion request
- **THEN** the API completes the monthend task through the existing completion flow
- **THEN** the API returns the resulting task state including completion metadata when present

#### Scenario: Creator edits their open clarification
- **WHEN** the authenticated creator of an open clarification submits a clarification text update
- **THEN** the API updates the clarification text through the existing clarification update flow
- **THEN** the API returns the updated clarification fully enriched: display references for all involved users and the resolve, edit-text and delete capability flags evaluated for the authenticated actor

#### Scenario: Eligible actor resolves a clarification
- **WHEN** an authenticated involved party, including the creator, submits a clarification resolution request with an optional resolution note
- **THEN** the API resolves the clarification through the existing clarification completion flow
- **THEN** the API returns the resolved clarification fully enriched: display references for all involved users and the resolve, edit-text and delete capability flags evaluated for the authenticated actor

#### Scenario: Resolving an info note is rejected
- **WHEN** an authenticated actor submits a resolution request for an info note
- **THEN** the API rejects the request with 409 Conflict

#### Scenario: Creator deletes their open clarification
- **WHEN** the authenticated creator of an open clarification submits a clarification deletion request
- **THEN** the API permanently removes the clarification
- **THEN** the API returns a 204 No Content response

#### Scenario: Creator cannot delete a done clarification
- **WHEN** the authenticated creator of a done clarification submits a clarification deletion request
- **THEN** the API rejects the request

### Requirement: Clarification responses are enriched by the REST adapter using the authenticated actor
Every endpoint that returns a clarification (create, update, complete and overview) SHALL return it fully enriched: its kind, display references (identifier and full name) for every user the clarification refers to, and the capability flags for resolving, editing the text and deleting, evaluated for the authenticated actor. All clarification-returning endpoints SHALL use the same enriched shape.

#### Scenario: Mutation response carries enriched clarification without re-fetch
- **WHEN** an authenticated actor creates, updates, or completes a clarification
- **THEN** the response contains the same fully enriched clarification shape as an overview entry
- **THEN** the client can update its local overview state directly from the mutation response without issuing a separate overview request

#### Scenario: Capability flags reflect the authenticated actor's permissions
- **WHEN** an endpoint returns a clarification to an authenticated actor
- **THEN** the edit-text flag is `true` only when the authenticated actor is the creator, the clarification is not ZEP-sourced, and it is open or an info note
- **THEN** the resolve flag is `true` only when the authenticated actor is an involved party, the clarification is of kind `CLARIFICATION` and it is open
- **THEN** the delete flag is `true` only when the authenticated actor is the creator, the clarification is not system-created, and it is open or an info note
