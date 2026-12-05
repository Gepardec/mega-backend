## MODIFIED Requirements

### Requirement: ZepMailboxPort and ZEP mail models reside in the monthend domain
The system SHALL define `ZepMailboxPort`, `ZepRawMail`, `ZepMailParseResult`, `ZepProjektzeitEntry`, and `ZepMailMessageParser` in the monthend domain. No `jakarta.mail` types SHALL appear outside `ImapZepMailboxAdapter`.

`ZepMailboxPort` SHALL be a month-end outbound port exposing `List<ZepRawMail> fetchUnreadMessages()`.

`ZepRawMail(String subject, String htmlBody)` and `ZepProjektzeitEntry` SHALL be Java records in the month-end domain model.

`ZepMailMessageParser` SHALL be a pure month-end domain service with no infrastructure dependencies.

#### Scenario: Unread messages from ZEP sender are returned as domain values
- **WHEN** `ZepMailboxPort.fetchUnreadMessages()` is called
- **THEN** it returns only unread messages from the configured ZEP sender address as `ZepRawMail` records

#### Scenario: Valid ZEP mail body is parsed into a ZepProjektzeitEntry
- **WHEN** a `ZepRawMail` with a matching subject and required HTML table fields is passed to `ZepMailMessageParser`
- **THEN** the parser returns a `ZepMailParseResult` with a populated `ZepProjektzeitEntry`

#### Scenario: Message with blank Anmerkung returns empty parse result
- **WHEN** the table contains an `Anmerkung` row but its value is blank
- **THEN** the parser returns a `ZepMailParseResult` with an empty `Optional<ZepProjektzeitEntry>`
