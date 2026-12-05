# Design

## Context

See proposal.md for the motivation. Current state:

- `GmailServiceImpl` (legacy `service/`) builds a Gmail client from the `GoogleCredentials` bean produced by `GoogleCredentialsProducer` (Gmail read-only scope, delegated to the workspace user). It sends a `users.watch` request with the label filter and the Pub/Sub topic from `GoogleCloudConfig`, and it catches and logs every `IOException`/`GeneralSecurityException`.
- Three callers use it:
  - `LifecycleObserver.watchGmailInbox` calls `watchInbox()` on `StartupEvent`, only when `ConfigUtils.isProfileActive("prod")`.
  - `MailSchedules.renewMailboxWatch` calls it daily at 06:00.
  - `WatchInboxResourceImpl` calls it from `/watch-inbox/watch`.
- `GoogleCloudConfig` and `GoogleCredentials` have no other users.
- Gmail pushes "new mail" to Pub/Sub, and Pub/Sub calls `ZepMailWebhookResource` (`/pubsub/message-received`). The webhook then runs `CreateClarificationFromZepMailUseCase`, which reads over IMAP through `ZepMailboxPort` / `ImapZepMailboxAdapter`. `MailResourceImpl.retrieveZepEmailsFromInbox` calls the same use case.
- `MonthEndCronResource` implements the generated `CronApi`. The generator (`jaxrs-spec`, `useTags`) produces one interface per tag. The resource carries `@RolesAllowed("mega-cron:sync")` at class level.
- `HexagonalArchitectureTest.thirdPartyIntegrationsOnlyInSharedOutboundAdapter` covers ZEP, Personio, Jakarta Mail and the Quarkus mailer, but not the Google clients.

## Goals / Non-Goals

**Goals:**
- One path for each ZEP mailbox concern, inside month-end: watch, webhook import and manual import.
- Gmail API and Google auth types appear only in `shared/adapter/outbound/mail`, and ArchUnit enforces this.

**Non-Goals:**
- Changing how mails are read (IMAP stays) or how they are parsed.
- Moving `/config` or `/info`, or deleting the `YearMonthParamConverter` that looks unused.
- Replacing the profile check with a configuration property.

## Decisions

### 1. API contract: ZEP mail import

| | |
|---|---|
| Method / path | `POST /monthend/zep-mails/import` |
| Tag | `Cron` (joins `generateMonthEndTasks` in `CronApi`) |
| Security | `mega-cron` client-credentials scheme, role `mega-cron:mail` |
| Request body | none |
| Response | `204 No Content`, no body |
| Errors | `403` caller lacks `mega-cron:mail`; `500` unexpected failure during the import (default mapping) |
| Removed paths | `GET /mail/send-reminder`, `GET /mail/retrieve-zep-mails`, `GET /mail/ping`, `POST /watch-inbox/watch`, `POST /watch-inbox/stop` (none were in the contract) |

- Why this path: it names the thing acted on (ZEP mails) under month-end. `/monthend/clarifications/...` was the alternative, but it would sit next to `/monthend/clarifications/{clarificationId}` and imply that the endpoint returns or creates a single clarification.
- Why `204` rather than the legacy `200` with an error text body: per-mail failures are already reported through `ZepMailProcessingFailedEvent` mails, and anything else falls back to the default error mapping.
- `MonthEndCronResource` implements the new `CronApi` method with a method-level `@RolesAllowed("mega-cron:mail")`, which overrides the class-level `mega-cron:sync`.

### 2. A separate watch port, not a method on `ZepMailboxPort`

Month-end gets `ZepMailboxWatchPort` (`void watch()`) in `application/port/outbound`. `GmailZepMailboxWatchAdapter` in `shared/adapter/outbound/mail` implements it.

- **Alternative:** add `watch()` to `ZepMailboxPort`. Rejected: one adapter class would then have to combine Jakarta Mail (IMAP) and the Gmail API, or the port would need two half-implementations. The two concerns also change independently: reading could move to the Gmail API without changing the watch.

### 3. Use case and inbound adapter

- `WatchZepMailboxUseCase` (`void watch()`) in `port/inbound`. `WatchZepMailboxService` (`@ApplicationScoped`, `@Transactional` per the ArchUnit rule; it does no persistence) calls the port.
- `ZepMailboxWatchScheduler` in `monthend/adapter/inbound` holds both triggers:
  - `void onStartup(@Observes StartupEvent)`: runs only when `ConfigUtils.isProfileActive("prod")`, as today.
  - `@Scheduled(identity = "Renew the mailbox watch for the Gmail API every day at 06:00", cron = "0 0 6 * * ? *")`: the existing identity and cron are kept.
  - Both catch `RuntimeException` from the use case and log it with `Log.error(..., e)`. The startup observer must never fail startup.
- Inbound adapters call use cases, not ports, so the scheduler cannot inject the port directly.

### 4. Failures surface as exceptions from the adapter

The Gmail adapter wraps `IOException`/`GeneralSecurityException` in an unchecked exception instead of swallowing them. The scheduler catches and logs it (decision 3). The port therefore reports failures honestly, and the "log, don't stop" policy lives in the inbound adapter where the spec places it. It logs at `INFO` before the call and after success. It does not log the watch response body.

### 5. Fold the Google config and credentials into the adapter

`GmailZepMailboxWatchAdapter` takes its settings through constructor `@ConfigProperty` injection, as `ImapZepMailboxAdapter` does:
- `mega.google.service-account-key`
- `mega.google.gmail.api.application-name`
- `mega.google.gmail.api.workspace-user`
- `mega.google.gmail.api.label-filter`
- `mega.google.pubsub.topic`

It builds the delegated `GoogleCredentials` (Gmail read-only scope) and the `Gmail` client itself. `GoogleCloudConfig` and `GoogleCredentialsProducer` are deleted. No config keys change.

- **Alternative:** move both classes into the mail adapter package unchanged. Rejected: they would stay a CDI-wide `GoogleCredentials` bean and a config holder with a single consumer.

### 6. ArchUnit coverage

Add `com.google.api.services.gmail..`, `com.google.api.client..` and `com.google.auth..` to `thirdPartyIntegrationsOnlyInSharedOutboundAdapter`. Guava (`com.google.common..`) stays allowed.

## Risks / Trade-offs

- **The watch no longer starts on deploy and nobody notices.** → Startup and daily behaviour are unchanged. Unit tests cover the profile gate and the catch-and-log on both triggers. After the deploy to QA, check the startup log line.
- **Swagger users lose `/watch-inbox/*` and `/mail/send-reminder`.** → Agreed with the user. A restart forces a watch, and reminders run from the 07:00 schedule.
- **The `feature-735` environment in mega-backend-ci still defines cron jobs for the removed endpoints.** → It is a stale feature environment. The cron jobs will get 404s there. Flag it to the user; no change in this repo.
- **Building credentials per call instead of once.** → It happens once a day plus once at startup. Not worth caching.

## Migration Plan

Code and contract only. The removed endpoints have no callers in main, qa, prod or dev. Rollback is a git revert.
