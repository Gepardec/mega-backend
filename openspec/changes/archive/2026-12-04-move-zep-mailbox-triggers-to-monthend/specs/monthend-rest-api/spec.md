## ADDED Requirements

### Requirement: Internal ZEP mail import is available through the API contract
The system SHALL provide `POST /monthend/zep-mails/import` in the OpenAPI contract for operational callers. The endpoint SHALL run the same ZEP mail import as the Pub/Sub webhook: it reads the unread ZEP mails and creates clarifications from them. It SHALL return `204 No Content` once the import has finished. The endpoint SHALL require the internal mail cron role of the client-credentials scheme and SHALL carry the `Cron` tag.

#### Scenario: Ops caller triggers the ZEP mail import
- **WHEN** an internal caller with the mail cron role submits `POST /monthend/zep-mails/import` while the mailbox holds one valid unread ZEP mail
- **THEN** the API creates a clarification from that mail
- **THEN** the API returns `204 No Content`

#### Scenario: Caller without the mail cron role cannot trigger the import
- **WHEN** an authenticated caller without the mail cron role submits `POST /monthend/zep-mails/import`
- **THEN** the API rejects the request as forbidden

#### Scenario: Import endpoint carries the Cron tag
- **WHEN** the contract is inspected for the tags carried by `POST /monthend/zep-mails/import`
- **THEN** the endpoint carries the `Cron` tag
