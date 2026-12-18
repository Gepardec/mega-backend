# Spec Delta

## ADDED Requirements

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

## REMOVED Requirements

### Requirement: Notification sends template mails only through its mail port
**Reason**: The port no longer takes a mail id with free-form template and subject parameters.
**Migration**: Replaced by "Notification mails are typed values sent through one port".

### Requirement: Mail notification ids select the mail template
**Reason**: Mail ids and convention-based template lookup are replaced by typed mails with build-time checked templates.
**Migration**: Replaced by "Each mail kind has one template and one German subject".

### Requirement: The shared mail adapter renders notification templates
**Reason**: The placeholder replacement and the reminder two-pass render are replaced by one shared template layout.
**Migration**: Replaced by "Notification mails share one layout".
