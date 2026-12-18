# Notification Clarification Lifecycle

## Purpose

Defines how notification reacts to clarification lifecycle events (created, updated, completed, deleted) to send notification emails, and specifies the `NotificationMailPort` outbound port that abstracts HTML template email sending, implemented by the shared mail adapter.

## Requirements

### Requirement: Clarification lifecycle events trigger notification emails via CDI observation
The system SHALL provide a `ClarificationLifecycleNotificationAdapter` inbound adapter in notification that observes `ClarificationCreatedEvent`, `ClarificationUpdatedEvent`, `ClarificationCompletedEvent`, and `ClarificationDeletedEvent` via CDI `@Observes`. For each event the adapter SHALL send the corresponding notification mail via `NotificationMailPort`.

The adapter SHALL suppress the `ClarificationCreatedEvent` notification when the clarification's `sourceSystem` is `ZEP`.

The adapter SHALL skip project-level clarifications (where `subjectEmployeeId` is null) for all event types — project-level clarifications have no individual subject employee to notify.

For `CREATED`, `UPDATED`, and `DELETED` events, the adapter SHALL determine recipients based on creator identity:
- If the creator is one of the eligible project leads, the adapter SHALL send a single notification to the subject employee.
- If the creator is the subject employee, the adapter SHALL fan out and send one notification to each eligible project lead.

For `COMPLETED` events, if the clarification creator is the system actor (`SystemActor.USER_ID`), the adapter SHALL skip the notification and log that no notification was sent.

#### Scenario: MEGA-sourced clarification created by a lead notifies the subject employee
- **WHEN** a `ClarificationCreatedEvent` is fired with `sourceSystem = MEGA` and the creator is one of the eligible project leads
- **THEN** the notification adapter sends a single `CLARIFICATION_CREATED` mail to the subject employee

#### Scenario: MEGA-sourced clarification created by the subject employee notifies all eligible leads
- **WHEN** a `ClarificationCreatedEvent` is fired with `sourceSystem = MEGA` and the creator is the subject employee
- **THEN** the notification adapter sends a `CLARIFICATION_CREATED` mail to each eligible project lead (one email per lead)

#### Scenario: ZEP-sourced clarification creation does not trigger notification
- **WHEN** a `ClarificationCreatedEvent` is fired with `sourceSystem = ZEP`
- **THEN** the notification adapter suppresses the mail and logs that no notification was sent

#### Scenario: Clarification text updated by a lead notifies the subject employee
- **WHEN** a `ClarificationUpdatedEvent` is fired and the actor is one of the eligible project leads
- **THEN** the notification adapter sends a single `CLARIFICATION_UPDATED` mail to the subject employee

#### Scenario: Clarification text updated by the subject employee notifies all eligible leads
- **WHEN** a `ClarificationUpdatedEvent` is fired and the actor is the subject employee
- **THEN** the notification adapter sends a `CLARIFICATION_UPDATED` mail to each eligible project lead (one email per lead)

#### Scenario: Clarification completion triggers notification to creator
- **WHEN** a `ClarificationCompletedEvent` is fired and the creator is not the system actor
- **THEN** the notification adapter sends a `CLARIFICATION_COMPLETED` mail to the clarification creator

#### Scenario: Clarification completion skipped for system-actor creator
- **WHEN** a `ClarificationCompletedEvent` is fired and the creator is the system actor (`SystemActor.USER_ID`)
- **THEN** the notification adapter skips the notification and logs that no notification was sent

#### Scenario: Clarification deleted by a lead notifies the subject employee
- **WHEN** a `ClarificationDeletedEvent` is fired and the creator is one of the eligible project leads
- **THEN** the notification adapter sends a single `CLARIFICATION_DELETED` mail to the subject employee

#### Scenario: Clarification deleted by the subject employee notifies all eligible leads
- **WHEN** a `ClarificationDeletedEvent` is fired and the creator is the subject employee
- **THEN** the notification adapter sends a `CLARIFICATION_DELETED` mail to each eligible project lead (one email per lead)

### Requirement: Notification mails are typed values sent through one port
The system SHALL send every notification mail through notification's single outbound mail port. Each call SHALL carry one typed mail that names its kind, its recipient (email address and first name) and exactly the data that kind of mail displays. The port SHALL NOT accept free-form template or subject parameters. The port SHALL stay in notification; its implementation SHALL live in the shared mail adapter.

#### Scenario: Notification sends mails only via the port
- **WHEN** notification needs to send an email
- **THEN** it passes one typed mail to the mail port and sends no mail by any other means

#### Scenario: A mail kind cannot be sent without the data it displays
- **WHEN** a clarification-created mail is prepared
- **THEN** the creator's first name and the clarification text are mandatory parts of that mail and it cannot be built without them

### Requirement: Each mail kind has one template and one German subject
Each mail kind SHALL map to exactly one body template and one German subject. The mail kinds are the six scheduled reminders (`EMPLOYEE_CHECK_PROJECTTIME`, `OM_CONTROL_EMPLOYEES_CONTENT`, `PL_PROJECT_CONTROLLING`, `OM_RELEASE`, `OM_ADMINISTRATIVE`, `OM_SALARY`), the clarification lifecycle mails and the ZEP processing error mail. Templates and subjects that no mail kind uses SHALL NOT exist.

#### Scenario: Clarification-created mail keeps its subject
- **WHEN** a clarification-created mail from creator "Tobias" is sent
- **THEN** the subject is "MEGA: Anmerkung von Tobias erhalten", preceded by the configured subject prefix if one is set

#### Scenario: Reminder mail keeps its subject
- **WHEN** the `PL_PROJECT_CONTROLLING` reminder is sent
- **THEN** the subject is "Reminder: Projekte kontrollieren und abrechnen", preceded by the configured subject prefix if one is set

### Requirement: Notification mails share one layout
All notification mails SHALL be HTML mails rendered from one shared layout that greets the recipient by first name and embeds the MEGA-Dash logo inline. Reminder mails SHALL show their task list inside that layout together with the MEGA-Dash link. Line breaks in clarification text and error messages SHALL be rendered as HTML line breaks. A template that references data its mail kind does not provide SHALL fail the build.

#### Scenario: Reminder mail renders inside the shared layout
- **WHEN** the `EMPLOYEE_CHECK_PROJECTTIME` reminder is sent to "Elli"
- **THEN** the body starts with "Hallo Elli,", lists the reminder's tasks including the wiki checklist link, links to the MEGA-Dash and shows the logo

#### Scenario: Clarification-completed mail greets the creator
- **WHEN** a clarification created by "Clara" for subject employee "Elli" is completed
- **THEN** Clara receives a mail starting with "Hallo Clara," that shows the clarification text and states that it was marked as done

#### Scenario: Multi-line clarification text keeps its line breaks
- **WHEN** a clarification mail is sent for a text containing a line break
- **THEN** the mail body shows the text on two lines
