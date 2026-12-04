## ADDED Requirements

### Requirement: The ZEP mailbox watch is kept active
The system SHALL ask the mail provider to report new ZEP mails through the Pub/Sub webhook. With the production profile active, it SHALL start this mailbox watch at application startup. It SHALL renew the watch every day at 06:00. A failed start or renewal SHALL be logged as an error and SHALL NOT stop the application or the schedule.

#### Scenario: Watch starts at startup in production
- **WHEN** the application starts with the production profile active
- **THEN** the system starts the ZEP mailbox watch

#### Scenario: Watch is not started at startup outside production
- **WHEN** the application starts without the production profile
- **THEN** the system does not start the ZEP mailbox watch at startup

#### Scenario: Watch is renewed daily
- **WHEN** the daily 06:00 schedule fires
- **THEN** the system renews the ZEP mailbox watch

#### Scenario: Failed watch does not stop the application
- **WHEN** the mail provider rejects the watch request at startup
- **THEN** the system logs the failure as an error
- **THEN** the application finishes starting
