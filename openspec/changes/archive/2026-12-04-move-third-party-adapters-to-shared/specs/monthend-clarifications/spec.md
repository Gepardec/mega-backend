## ADDED Requirements

### Requirement: ZEP mail processing failures fire a domain event
The system SHALL define `ZepMailProcessingFailedEvent` in `hexagon/monthend/domain/event/`. The event SHALL carry the creator `UserId` (optional, populated when the creator could be resolved), creator email (optional), error message, and raw mail content (subject + HTML body). The event SHALL be a Java record.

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

## REMOVED Requirements

### Requirement: ZEP mail processing failure fires ZepMailProcessingFailedEvent
**Reason**: The "notification BC" wording goes. The requirement is split into firing the event (month-end) and reacting to it (notification).
**Migration**: Replaced by "ZEP mail processing failures fire a domain event" and "Notification reports ZEP mail processing failures to the creator". The behaviour is unchanged.
