# Proposal

## Why

The legacy `rest/` and `service/` packages still hold manual trigger endpoints (`/mail/*`, `/watch-inbox/*`) and the Gmail inbox watch. These run outside the hexagon and outside the OpenAPI contract, and most of them duplicate in-app schedulers. Their only use was triggering jobs from Swagger UI; nothing external calls them. The ZEP mailbox should live entirely in month-end: the Pub/Sub webhook, the import and the watch that keeps the webhook fed.

## What Changes

- **BREAKING (internal only)** Remove `GET /mail/send-reminder`, `GET /mail/retrieve-zep-mails`, `GET /mail/ping`, `POST /watch-inbox/watch` and `POST /watch-inbox/stop`. Reminders keep running from the daily in-app schedule. The mailbox watch keeps running at startup and on its daily renewal.
- Add `POST /monthend/zep-mails/import` to the OpenAPI contract under the `Cron` tag. It is secured by the internal client-credentials scheme with the mail cron role and runs the same ZEP mail import as the Pub/Sub webhook. It replaces `GET /mail/retrieve-zep-mails` as the manual recovery trigger.
- Move the Gmail inbox watch into the hexagon. Month-end owns starting and renewing the watch, and the Gmail API call moves into the shared mail adapter. Behaviour is unchanged: the watch starts at application startup in the production profile and renews daily at 06:00. A failed watch is logged and does not stop the application.
- Delete the legacy Gmail service, the mail and watch-inbox resources, the legacy mail schedule and the Gmail part of the startup observer. The Google credentials producer and the Google Cloud config move along with the Gmail adapter.
- Out of scope: `/config` and `/info` stay in `rest/` for a follow-up change.

## Capabilities

### New Capabilities

_None._

### Modified Capabilities

- `monthend-zep-mail-processing`: adds the requirement that the ZEP mailbox watch is started at startup and renewed daily, and that a failed watch does not stop the application.
- `monthend-rest-api`: adds the internal ZEP mail import endpoint, its role and its `Cron` tag.

## Impact

- **API**: removes five legacy endpoints that are not in the OpenAPI contract and adds one `Cron` endpoint to it. Only the `feature-735` values file in mega-backend-ci references the removed endpoints, as cron jobs. main, qa, prod and dev define none.
- **Code**:
  - Removed: `rest/api|impl/MailResource*`, `rest/api|impl/WatchInboxResource*`, `service/api|impl/GmailService*` (`service/` disappears), `application/schedule/MailSchedules`, and `watchGmailInbox` in `LifecycleObserver`.
  - Added: month-end use case, outbound port and inbound adapters; a Gmail watch adapter in `shared/adapter/outbound/mail`.
  - `GoogleCredentialsProducer` and `GoogleCloudConfig` move out of `application/`.
- **Architecture test**: the third-party rule also covers the Gmail API and Google auth client packages.
- **Security**: the `mega-cron:mail` role stays in use. No Keycloak change is needed.
- **Dependencies**: none added or removed.
