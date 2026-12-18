# Spec Delta

## ADDED Requirements

### Requirement: Only clarifications that need action trigger mails
Notification SHALL send clarification mails only for clarifications of kind `CLARIFICATION`. Info notes SHALL never trigger a mail. The actor who caused an event SHALL never receive a mail about it.

#### Scenario: Info note created by an employee triggers no mail
- **WHEN** the subject employee creates an info note in a project with several leads
- **THEN** no mail is sent

#### Scenario: Info note created by a lead triggers no mail
- **WHEN** a project lead creates an info note for a project employee
- **THEN** no mail is sent

### Requirement: Creating a clarification notifies the other involved parties
When a clarification of kind `CLARIFICATION` is created in MEGA, notification SHALL send a creation mail to every involved party except the creator: to each lead in the snapshot if the subject employee created it, to the subject employee if a lead created it for them, and to the other leads in the snapshot if a lead created it at project level. Clarifications created from ZEP mails SHALL trigger no creation mail, because ZEP has already mailed the employee.

#### Scenario: Employee clarification notifies all leads
- **WHEN** the subject employee creates a clarification in a project with leads Anna and Max
- **THEN** Anna and Max each receive a creation mail

#### Scenario: Lead clarification for an employee notifies the employee
- **WHEN** a lead creates a clarification for a project employee
- **THEN** only the subject employee receives a creation mail

#### Scenario: Project-level clarification notifies the other leads
- **WHEN** lead Anna creates a project-level clarification in a project with leads Anna, Max and Lea
- **THEN** Max and Lea each receive a creation mail and Anna receives none

#### Scenario: Project-level clarification by the only lead sends no mail
- **WHEN** the only lead of a project creates a project-level clarification
- **THEN** no mail is sent

#### Scenario: ZEP-sourced clarification triggers no creation mail
- **WHEN** a clarification is created from a ZEP mail
- **THEN** no creation mail is sent

### Requirement: Deleting a clarification notifies the creation recipients
When an open clarification of kind `CLARIFICATION` is deleted, notification SHALL send a deletion mail to the same recipients a creation mail would go to, including for ZEP-sourced clarifications.

#### Scenario: Employee deletes their clarification
- **WHEN** the subject employee deletes their open clarification in a project with leads Anna and Max
- **THEN** Anna and Max each receive a deletion mail

#### Scenario: Lead deletes a project-level clarification
- **WHEN** lead Anna deletes her open project-level clarification in a project with leads Anna and Max
- **THEN** only Max receives a deletion mail

### Requirement: Resolving a clarification notifies its creator
When a clarification is resolved, notification SHALL send a resolution mail to its creator, unless the creator resolved it or the creator is the system actor.

#### Scenario: Lead resolves an employee clarification
- **WHEN** lead Anna resolves a clarification created by employee Tobias
- **THEN** Tobias receives a resolution mail

#### Scenario: Creator resolves their own clarification
- **WHEN** the creator resolves their own clarification
- **THEN** no mail is sent

#### Scenario: System-created clarification is resolved
- **WHEN** a clarification created by the system actor is resolved
- **THEN** no mail is sent

### Requirement: Editing a clarification text sends no mail
Notification SHALL NOT send a mail when the text of a clarification or info note is edited. The current text is visible in the MEGA-Dash.

#### Scenario: Employee edits their clarification
- **WHEN** the subject employee edits the text of their open clarification
- **THEN** no mail is sent

### Requirement: Clarification mails carry their context
Every creation, deletion and resolution mail SHALL name the project, the month, the creator and, if present, the subject employee, and SHALL contain the clarification text. A mail that goes to several recipients SHALL list the other recipients and state that any of them can resolve the clarification. A resolution mail SHALL name the resolver and contain the resolution note if one was given. Only a creation mail SHALL ask the recipient to mark the clarification as done in the MEGA-Dash.

#### Scenario: Creation mail to several leads shows the context
- **WHEN** employee Tobias creates a clarification in project "Alpha" for November 2026 and leads Günter and Anna are notified
- **THEN** Günter's mail names project "Alpha", November 2026 and Tobias, contains the text, states that Anna received it too and that either of them can resolve it, and asks to mark it as done in the MEGA-Dash

#### Scenario: Resolution mail shows resolver and note
- **WHEN** lead Anna resolves Tobias's clarification with the note "booked on project Beta"
- **THEN** Tobias's mail names Anna as resolver and contains "booked on project Beta"

#### Scenario: Deletion mail has no call to action
- **WHEN** a deletion mail is sent
- **THEN** it does not ask the recipient to mark anything as done

## REMOVED Requirements

### Requirement: Clarification lifecycle events trigger notification emails via CDI observation
**Reason**: Recipients now depend on the clarification kind, project-level clarifications are notified, edits no longer trigger mails, and the creator may resolve their own clarification.
**Migration**: Replaced by "Only clarifications that need action trigger mails", "Creating a clarification notifies the other involved parties", "Deleting a clarification notifies the creation recipients", "Resolving a clarification notifies its creator" and "Editing a clarification text sends no mail".
