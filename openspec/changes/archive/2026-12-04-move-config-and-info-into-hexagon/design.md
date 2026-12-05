# Design

## Context

See proposal.md for the motivation. Current state:

- **`/config`.** `ConfigResource` and `ConfigResourceImpl` (`@PermitAll`) build a `ConfigDto` with 9 fields from `OAuthConfig`, `ApplicationConfig`, `ZepConfig`, `PersonioConfig` and `NotificationConfig`. mega-frontend-v2 reads `clientId`, `issuer`, `scope`, `zepOrigin` and `personioOrigin`. Its `Config` type also declares `version` and `budgetCalculationExcelUrl`, but it never reads either one.
- **`/info`.** `ApplicationInfoResource` and `ApplicationInfoResourceImpl` (`@PermitAll`) return `ApplicationInfoDto`. Dates use `@JsonFormat("dd.MM.yyyy HH:mm")` from `DateTimeConstants`, and `upTime` uses `DurationSerializer` (`"1d 2h 3m 4s"`). `ApplicationConfig` records `startAt` in `@PostConstruct`. `LifecycleObserver.initApplicationConfig` touches the bean at startup, so that the time is taken at startup and not at the first request.
- **Build info.** `mega.info.build.version` (`${revision}`), `mega.info.build.date` (`${timestamp}`, Maven-filtered with the format `yyyy-MM-dd'T'HH:mm:ss`, in UTC), and `mega.info.git.commit`/`branch` (`COMMIT`/`BRANCH`, which CI passes as build args).
- **Shared users.** `ZepConfig` is used by `SharedRefRestMapper` (inbound) and by `AuthHeaders` and `ZepSoapProvider` (outbound). `PersonioConfig` is used by `PersonioHeadersFactory`. All hexagon services inject `Clock`, which the legacy `ClockProducer` produces.
- **Dead code.**
  - Nothing injects `Locale` or `ResourceBundle`; the mail adapter loads its own bundle.
  - Nothing throws `UnauthorizedException`.
  - Only `/config` reads `NotificationConfig`. The hexagon reads the same keys directly through `@ConfigProperty`.
- **Generator.** `jaxrs-spec` uses `useTags`, `returnResponse`, the model suffix `Dto` and `dateLibrary=java8`, so a `date-time` becomes an `OffsetDateTime`.

## Goals / Non-Goals

**Goals:**
- After the change, `com.gepardec.mega.rest` holds only `YearMonthParamConverter`. `com.gepardec.mega.application` keeps only the classes listed under Non-Goals.

**Non-Goals:**
- `LifecycleObserver`'s Liquibase run, `JacksonObjectMapperContextResolver`, the exception mappers, `LoggerProducer` and `MegaCronSecuritySchemaOASFilter`. These move or go in the follow-up framework-defaults change.
- Changing configuration keys or the values CI injects.
- `YearMonthParamConverter` and `YearMonthParamConverterProvider`. No generated API takes a `YearMonth` parameter today, but they are planned for later use, so they stay unchanged where they are.

## Decisions

### 1. API contract sketch

Tag **`Application`**: "Public application metadata for clients, available without authentication." Both operations declare `security: []`. Responses: `200`, and `500` through the common response. Neither has an error status of its own.

| Method | Path | Role | Response |
|---|---|---|---|
| GET | `/config` | none | `ClientConfig` |
| GET | `/info` | none | `ApplicationInfo` |

`ClientConfig` (all fields required and not nullable):
- `clientId`: string
- `issuer`: string
- `scope`: string, space-separated OIDC scopes
- `zepOrigin`: string, the ZEP base URL
- `personioOrigin`: string, the Personio base URL

`ApplicationInfo` (all fields required and not nullable):
- `version`: string
- `buildDate`: string, `date-time`
- `commit`: string
- `branch`: string
- `startedAt`: string, `date-time`

Removed from `/config`: `version`, `omMailAddresses`, `subjectPrefix`, `megaDashUrl`. Removed from `/info`: `upTime`. The paths stay the same.

The schemas are named `ClientConfig` and `ApplicationInfo`, so they are generated as `ClientConfigDto` and `ApplicationInfoDto`. `ClientConfig` says who the payload is for, and it does not clash with the configuration beans. The alternative, keeping the response shapes unchanged, was rejected: nobody reads the four `/config` fields, and the `/info` formats are non-standard for a field the v2 frontend has not consumed yet.

### 2. One resource in `shared`, no use case

`ApplicationResource` in `hexagon/shared/adapter/inbound/rest` is `@RequestScoped` and `@PermitAll`, and implements the generated `ApplicationApi`. It reads the configuration beans directly and maps them with a MapStruct `ApplicationRestMapper` next to it. Neither endpoint has domain behaviour, actor or transaction, so a use case would only pass values through. Reading `application`-layer beans from an inbound adapter is allowed by the dependency rules.

### 3. Configuration beans move to `hexagon/shared/application/configuration`

| Today | After |
|---|---|
| `ZepConfig`, `PersonioConfig`, `OAuthConfig` | same names, moved and otherwise unchanged |
| `ApplicationConfig` (build info, start time, locales) | `BuildInfo`: version, build date, commit, branch, `startedAt` |
| `NotificationConfig` | deleted |
| `ClockProducer` | moved to `hexagon/shared/application/configuration` |

The `application` package is the only place that both inbound and outbound adapters may depend on, and `user/application/*EmailsProducer` already sets the precedent for configuration beans there. The ArchUnit rules for application services apply only to classes that implement a `*UseCase`, so plain beans are fine there.

`BuildInfo` is `@Startup @ApplicationScoped`. In `@PostConstruct`, it sets `startedAt = OffsetDateTime.now(clock)` and turns the build date into an `OffsetDateTime` in UTC. This replaces the `LifecycleObserver.initApplicationConfig` workaround, which is deleted. The Liquibase observer method stays, see Non-Goals. The locale fields are dropped, because only the deleted `LocaleProducer` read them.

### 4. Build date as an instant

The Maven property changes from `yyyy-MM-dd'T'HH:mm:ss` to `yyyy-MM-dd'T'HH:mm:ss'Z'`, and the fallback in `application.yaml` from `2007-12-03T10:15:30` to `2007-12-03T10:15:30Z`. `BuildInfo` reads the property as an `Instant`. `maven.build.timestamp` is already UTC, so the `Z` makes that explicit rather than changing the value. The alternative was to keep a `LocalDateTime` and assume UTC in code, which hides the assumption.

### 5. Deleting dead code

The following are deleted together with their tests:
- `ConfigResource`, `ConfigResourceImpl`, `ConfigDto`, `ApplicationInfoResource`, `ApplicationInfoResourceImpl`, `ApplicationInfoDto` (legacy)
- `NotificationConfig`, `ApplicationConfig`, `DurationSerializer`, `DateTimeConstants`
- `LocaleProducer`, `ResourceBundleProducer`
- `UnauthorizedException`, `UnauthorizedExceptionMapper`

`ConfigDtoResourceTest` becomes `ApplicationResourceTest`, and `ZepConfigTest` moves with its class.

## Risks / Trade-offs

- **The v2 frontend's `Config` type still declares `version` and `budgetCalculationExcelUrl`.** → Neither is read, so the frontend keeps working. Removing them from the type is a frontend cleanup that can come later.
- **`@PermitAll` is missing from the new resource, and the frontend cannot start.** → `ApplicationResourceTest` calls both endpoints without `@TestSecurity` and expects `200`.
- **`/info` consumers relied on the old format.** → There are none today: neither the frontend nor the CI repos call `/info`.
- **A CI or Docker build overrides `timestamp` without a zone.** → Only `pom.xml` sets it. The repository and `mega-backend-ci` show no override. If one appears, startup fails while parsing the `Instant`, and that fails visibly.

## Migration Plan

Deploy the backend. mega-frontend-v2 keeps working without a release because it only reads fields that remain. To roll back, revert the commit.
