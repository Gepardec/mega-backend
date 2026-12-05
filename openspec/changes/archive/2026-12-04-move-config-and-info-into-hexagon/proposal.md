# Proposal

## Why

`GET /config` and `GET /info` are the last REST endpoints outside the hexagon and outside the OpenAPI contract. They still use the legacy hand-written resources and builder DTOs. `/info` returns custom date and duration strings. The v2 frontend needs `/config` before login and will call `/info` again. Moving both into the contract makes the whole API surface contract-first. It also deletes the legacy code that no longer has any users.

## What Changes

- Add `GET /config` and `GET /info` to the OpenAPI contract under a new `Application` tag. Both are public (no authentication), and a new resource in `shared/adapter/inbound/rest` implements them.
- **BREAKING** `GET /config` returns only the fields the frontend reads: client id, issuer, scope, ZEP origin and Personio origin. It drops `version`, `omMailAddresses`, `subjectPrefix` and `megaDashUrl`, which no client reads.
- **BREAKING** `GET /info` returns the build date and start time as ISO-8601 date-times, not `dd.MM.yyyy HH:mm`. It drops `upTime`, which a client can derive from the start time. Nothing calls `/info` today.
- Move `ZepConfig`, `PersonioConfig`, `OAuthConfig`, the build info and `ClockProducer` into `hexagon/shared/application`.
- Delete the legacy `/config` and `/info` resources and DTOs, plus `ApplicationConfig`, `NotificationConfig`, `DurationSerializer`, `DateTimeConstants`, `LocaleProducer`, `ResourceBundleProducer` and `UnauthorizedException` with its mapper. `YearMonthParamConverter` and its provider stay where they are, because they are planned for later use.
- Out of scope, for a follow-up change on framework defaults: `LifecycleObserver` (Liquibase at startup), `JacksonObjectMapperContextResolver`, the remaining exception mappers, `LoggerProducer` and `MegaCronSecuritySchemaOASFilter`.

## Capabilities

### New Capabilities

- `shared-application-rest-api`: the public endpoints that serve the frontend's runtime configuration and the running build's information.

### Modified Capabilities

_None._ `rest-api-conventions` already requires every endpoint to be in the contract, and these two endpoints are now brought into line with it.

## Impact

- **API:** `/config` loses four unread fields. `/info` changes its date format and loses `upTime`. The only consumer is mega-frontend-v2, which reads only the five remaining `/config` fields and does not call `/info`.
- **Code:** adds paths and schemas to `openapi.yaml`, one inbound REST resource and the moved configuration beans. Removes about 20 legacy classes from `com.gepardec.mega.application` and `com.gepardec.mega.rest`, and their tests. Only `YearMonthParamConverter` stays in `com.gepardec.mega.rest`.
- **Build:** the Maven build timestamp format gains a UTC `Z` suffix, so the build date can be read as an instant.
- **Configuration:** the property keys stay the same.
