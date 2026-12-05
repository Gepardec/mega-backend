# Spec Delta

## MODIFIED Requirements

### Requirement: ZEP mail webhook triggers clarification creation in monthend
The system SHALL provide a `ZepMailWebhookResource` REST adapter in monthend that exposes the `/pubsub/message-received` endpoint. On receipt of a Pub/Sub notification the adapter SHALL invoke `CreateClarificationFromZepMailUseCase`. The adapter SHALL return HTTP 200 on success and HTTP 500 on unhandled exception, so Pub/Sub keeps retrying failed deliveries. The 500 response SHALL be a problem that does not contain the exception message.

#### Scenario: Webhook invocation triggers clarification creation
- **WHEN** a POST request is received at `/pubsub/message-received`
- **THEN** the adapter invokes `CreateClarificationFromZepMailUseCase` and returns HTTP 200

#### Scenario: Unhandled exception returns HTTP 500
- **WHEN** `CreateClarificationFromZepMailUseCase` throws an unhandled exception
- **THEN** the adapter returns HTTP 500 with a problem body
- **THEN** the response body does not contain the exception message
