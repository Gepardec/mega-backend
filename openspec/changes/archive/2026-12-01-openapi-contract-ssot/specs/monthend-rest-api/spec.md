# Spec Delta

## MODIFIED Requirements

### Requirement: Shared monthend endpoints expose monthend actions
The system SHALL provide shared monthend REST endpoints that allow authenticated employee or project-lead actors to complete monthend tasks, edit open clarification text when they are the creator, resolve clarifications when they are an involved party other than the creator, and delete their own open clarifications.

#### Scenario: Eligible actor completes a monthend task
- **WHEN** an authenticated eligible actor submits a task completion request
- **THEN** the API completes the monthend task through the existing completion flow
- **THEN** the API returns the resulting task state including completion metadata when present

#### Scenario: Creator edits their open clarification
- **WHEN** the authenticated creator of an open clarification submits a clarification text update
- **THEN** the API updates the clarification text through the existing clarification update flow
- **THEN** the API returns the updated clarification fully enriched: display references for all involved users and the resolve, edit-text and delete capability flags evaluated for the authenticated actor

#### Scenario: Eligible actor resolves a clarification
- **WHEN** an authenticated involved party who is not the creator submits a clarification resolution request with an optional resolution note
- **THEN** the API resolves the clarification through the existing clarification completion flow
- **THEN** the API returns the resolved clarification fully enriched: display references for all involved users and the resolve, edit-text and delete capability flags evaluated for the authenticated actor

#### Scenario: Creator deletes their open clarification
- **WHEN** the authenticated creator of an open clarification submits a clarification deletion request
- **THEN** the API permanently removes the clarification
- **THEN** the API returns a 204 No Content response

#### Scenario: Creator cannot delete a done clarification
- **WHEN** the authenticated creator of a done clarification submits a clarification deletion request
- **THEN** the API rejects the request

### Requirement: Clarification responses are enriched by the REST adapter using the authenticated actor
Every endpoint that returns a clarification (create, update, complete and overview) SHALL return it fully enriched: display references (identifier and full name) for every user the clarification refers to, and the capability flags for resolving, editing the text and deleting, evaluated for the authenticated actor. All clarification-returning endpoints SHALL use the same enriched shape.

#### Scenario: Mutation response carries enriched clarification without re-fetch
- **WHEN** an authenticated actor creates, updates, or completes a clarification
- **THEN** the response contains the same fully enriched clarification shape as an overview entry
- **THEN** the client can update its local overview state directly from the mutation response without issuing a separate overview request

#### Scenario: Capability flags reflect the authenticated actor's permissions
- **WHEN** an endpoint returns a clarification to an authenticated actor
- **THEN** the edit-text flag is `true` only when the authenticated actor is the creator and the clarification is open
- **THEN** the resolve flag is `true` only when the authenticated actor is an involved party, is not the creator, and the clarification is open
- **THEN** the delete flag is `true` only when the authenticated actor is the creator and the clarification is open

### Requirement: Internal monthend generation is available through the same API contract
The system SHALL provide an internal monthend generation endpoint in the same OpenAPI contract for operational callers. The endpoint SHALL trigger monthend task generation for the requested month and return the generation result with the number of created and skipped tasks. The month SHALL be encoded in the path.

#### Scenario: Ops caller triggers generation for a month
- **WHEN** an authenticated internal ops caller submits `POST /monthend/{month}/generate`
- **THEN** the API triggers monthend task generation for that month
- **THEN** the API returns the generation result including created and skipped counts

### Requirement: Bulk completion responses list only newly completed tasks
Both bulk completion endpoints SHALL respond with the list of tasks newly transitioned to `DONE`, each in the same task shape returned by single-task completion (`POST /monthend/tasks/{taskId}/complete`). Neither endpoint SHALL accept an actor or subject employee identifier.

#### Scenario: Already-completed tasks are omitted from the response
- **WHEN** some tasks in the requested scope of either endpoint are already `DONE`
- **THEN** the response lists only the tasks newly transitioned to `DONE`

#### Scenario: Re-issuing a completed request returns an empty completed list
- **WHEN** a caller re-submits a bulk request to either endpoint whose in-scope tasks are all already `DONE`
- **THEN** the API returns `200` with an empty list of completed tasks

### Requirement: Monthend status overview is available per capacity
The system SHALL provide `GET /monthend/{month}/status-overview` with a required `capacity` query parameter. With `capacity=EMPLOYEE` it SHALL return the tasks and clarifications where the authenticated actor is the subject. With `capacity=CONTROLLING` it SHALL return all tasks and clarifications for projects the authenticated actor leads. Both capacities SHALL return the same response shape.

#### Scenario: Actor retrieves their overview in the employee capacity
- **WHEN** an authenticated actor requests `GET /monthend/{month}/status-overview?capacity=EMPLOYEE`
- **THEN** the API returns tasks where the actor is the subject, including both open and completed tasks
- **THEN** the API returns all clarifications where the actor is the subject for that month, including both open and resolved clarifications

#### Scenario: Project lead retrieves their overview in the controlling capacity
- **WHEN** an authenticated project lead requests `GET /monthend/{month}/status-overview?capacity=CONTROLLING`
- **THEN** the API returns all tasks for projects the lead leads, including both open and completed tasks
- **THEN** the API returns all clarifications for projects the lead leads for that month, including both open and resolved clarifications

#### Scenario: Overview task entries carry display references and the capacity-aware completion flag
- **WHEN** an authenticated actor requests the status overview in either capacity
- **THEN** each overview task entry carries a display reference (identifier and name) of its project
- **THEN** each overview task entry carries a display reference (identifier and full name) of its subject employee, or `null` when it has none
- **THEN** each overview task entry carries a completion flag that is `true` only if the actor is eligible to complete that task and the task type is a duty of the requested capacity, and `false` otherwise

#### Scenario: Overview clarification entries carry display references and actor-based capability flags
- **WHEN** an authenticated actor requests the status overview in either capacity
- **THEN** each overview clarification entry carries display references for its creator and its subject employee, the latter `null` when it has none
- **THEN** each resolved overview clarification entry carries a display reference for the resolver and the resolution details
- **THEN** each overview clarification entry carries a resolve flag that is `true` if the actor is eligible to resolve that clarification and `false` otherwise
- **THEN** each overview clarification entry carries edit-text and delete flags that are `true` if the actor is the creator of that clarification and it is open, `false` otherwise
- **THEN** the clarification capability flags are the same in both capacities

#### Scenario: Project lead reads their own employee overview
- **WHEN** an authenticated project lead requests `GET /monthend/{month}/status-overview?capacity=EMPLOYEE`
- **THEN** the API returns only tasks and clarifications where the lead is the subject employee
- **THEN** the response is identical in shape to the overview in the controlling capacity

#### Scenario: Status overview without a capacity is rejected
- **WHEN** an authenticated actor requests `GET /monthend/{month}/status-overview` without the `capacity` query parameter
- **THEN** the API rejects the request with `400 Bad Request`

#### Scenario: Status overview with an invalid month is rejected
- **WHEN** an authenticated actor requests the status overview with a malformed `month`
- **THEN** the API rejects the request with `400 Bad Request`

### Requirement: Payroll month is available per capacity
The system SHALL provide `GET /monthend/payroll-month` with a required `capacity` query parameter. It SHALL return the payroll month resolved for the authenticated actor by the resolution rule of the requested capacity, as defined in the `payroll-month` capability: the employee rule for `capacity=EMPLOYEE`, the project-lead rule for `capacity=CONTROLLING`.

#### Scenario: Actor retrieves their payroll month in the employee capacity
- **WHEN** an authenticated actor requests `GET /monthend/payroll-month?capacity=EMPLOYEE`
- **THEN** the API returns the payroll month resolved by the employee rule in `yyyy-MM` format

#### Scenario: Project lead retrieves their payroll month in the controlling capacity
- **WHEN** an authenticated project lead requests `GET /monthend/payroll-month?capacity=CONTROLLING`
- **THEN** the API returns the payroll month resolved by the project-lead rule in `yyyy-MM` format

#### Scenario: The two capacities may resolve different months for the same actor
- **WHEN** an authenticated project lead requests the payroll month once with `capacity=EMPLOYEE` and once with `capacity=CONTROLLING`
- **THEN** each response reflects the rule of its capacity applied to the authenticated lead
- **THEN** the two responses may differ

#### Scenario: Payroll month without a capacity is rejected
- **WHEN** an authenticated actor requests `GET /monthend/payroll-month` without the `capacity` query parameter
- **THEN** the API rejects the request with `400 Bad Request`

#### Scenario: Unauthenticated caller cannot access the payroll month endpoint
- **WHEN** an unauthenticated caller requests `GET /monthend/payroll-month`
- **THEN** the API rejects the request as unauthorized

### Requirement: Monthend clarification creation takes an explicit subject
`POST /monthend/clarifications` SHALL take the clarification's subject only from `subjectEmployeeId` and SHALL NOT infer it from the caller. An omitted or `null` subject SHALL mean a project-level clarification, which only an eligible project lead of the requested project and month may create. A non-lead may name only themselves as subject. Every other request SHALL be rejected with `403 Forbidden`.

#### Scenario: Project lead creates a clarification with an explicit subject employee
- **WHEN** an authenticated eligible project lead of the requested project submits a clarification creation request to `POST /monthend/clarifications` with a `subjectEmployeeId`
- **THEN** the API creates a monthend clarification with the authenticated lead as creator and the specified employee as subject
- **THEN** the API returns the created clarification fully enriched: display references for all involved users and the resolve, edit-text and delete capability flags evaluated for the authenticated lead

#### Scenario: Project lead creates a project-level clarification without subject
- **WHEN** an authenticated eligible project lead of the requested project submits a clarification creation request to `POST /monthend/clarifications` without a `subjectEmployeeId`
- **THEN** the API creates a monthend clarification with the authenticated lead as creator and a null subject employee
- **THEN** the API returns the created clarification fully enriched

#### Scenario: Project lead creates a clarification for themselves in a project they lead
- **WHEN** an authenticated eligible project lead of the requested project submits a clarification creation request to `POST /monthend/clarifications` with their own id as `subjectEmployeeId`
- **THEN** the API creates a monthend clarification with the authenticated lead as both creator and subject

#### Scenario: Employee creates a clarification about themselves
- **WHEN** an authenticated actor who is not an eligible project lead of the requested project submits a clarification creation request to `POST /monthend/clarifications` with their own id as `subjectEmployeeId`
- **THEN** the API creates a monthend clarification with the authenticated actor as both creator and subject
- **THEN** the API returns `201 Created` with the fully enriched clarification

#### Scenario: Non-lead cannot create a project-level clarification
- **WHEN** an authenticated actor who is not an eligible project lead of the requested project submits a clarification creation request to `POST /monthend/clarifications` without a `subjectEmployeeId`
- **THEN** the API rejects the request with `403 Forbidden`
- **THEN** no clarification is created
- **THEN** this applies regardless of whether the actor holds the project-lead role for other projects

#### Scenario: Employee cannot create a clarification scoped to another employee
- **WHEN** an authenticated actor who is not an eligible project lead of the requested project submits a clarification creation request to `POST /monthend/clarifications` with a `subjectEmployeeId` referencing another user
- **THEN** the API rejects the request with `403 Forbidden`
- **THEN** no clarification is created

## REMOVED Requirements

### Requirement: Monthend REST API contract is defined spec-first
**Reason**: The rule applies to every bounded context and is now stated once in `rest-api-conventions` ("The OpenAPI contract is the single source of truth for the API surface").
**Migration**: None. The monthend endpoints stay in the canonical OpenAPI contract, and the REST adapters keep implementing the generated interfaces.
