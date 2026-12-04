# Design

## Context

See proposal.md for the motivation. Current state:

- **ZEP REST.** Each adapter in `shared/adapter/outbound/zep` calls a legacy service in `zep/rest/service`, which pages through a MicroProfile REST client in `zep/rest/client`:

  | Legacy service | Called by | Extra logic besides paging |
  |---|---|---|
  | `AttendanceService` | `ZepAttendanceAdapter` | month → `start_date`/`end_date`; sync and `Uni` variants |
  | `ProjectService` | `ZepProjectAdapter`, `ZepProjectTaskAdapter` | tasks: 404 → empty list; members: `ZepProjectEmployee.isActive(month)` filter when a month is given; sync and `Uni` variants |
  | `EmployeeService`, `EmploymentPeriodService` | `ZepEmployeeAdapter` | – |
  | `AbsenceService` | `ZepAbsenceAdapter` | keeps absences that overlap the month |
  | `MealService` | `ZepMealEntryAdapter` | keeps meals dated in the month |
  | `ReceiptService` | `ZepReceiptAdapter` | month → date range; attachment: blank filename → empty, null data → empty |
  | `RegularWorkingTimesService` | `ZepRegularWorkingTimesAdapter` | – |

  Each one repeats `Multi.createBy().repeating().uni(AtomicInteger::new, page -> client.x(..., page.incrementAndGet()).onFailure().invoke(warn)).whilst(ZepResponse::hasNext).map(ZepResponse::data).onItem().disjoint().collect().asList()`.
- **ZEP SOAP.** `ZepEmployeeAdapter` calls `ZepService` → `ZepServiceImpl` → `@Soap ZepSoapServiceImpl`, which uses the `ZepSoapPortType` produced by `ZepSoapProvider` (generated package `de.provantis.zep`).
- **Personio.** `PersonioEmployeeAdapter` uses `PersonioEmployeesClient`, DTOs and `AbsenceConstants`. Auth works through `PersonioHeadersFactory`, `PersonioAuthClient` and the `PersonioApiToken`/`PersonioClientToken` beans.
- **Health.** `application/health/*`, `ZepLivenessRestClient` and `PersonioLivenessClient` are the only users of `@CacheResult`, the `zep-liveness`/`personio-liveness` caches and `quarkus-cache`. The frontend polls `/health/well` but never displays the result.
- **Errors.** `ZepAttendanceMapper` throws `ZepServiceException`, and `ZepExceptionMapper` turns it into a bare 500. `ApplicationExceptionMapper` (`ExceptionMapper<Exception>`) does the same and logs the stack trace.
- **Config.** `ZepConfig` is used by `ZepSoapProvider`, `AuthHeaders`, `SharedRefRestMapper` (inbound deep links) and `ConfigResourceImpl`. `PersonioConfig` is used by `PersonioHeadersFactory` and `ConfigResourceImpl`.

## Goals / Non-Goals

**Goals:**
- After the change, no code under `com.gepardec.mega.zep` or `com.gepardec.mega.personio` remains. Each adapter calls its REST client or SOAP client directly.
- ZEP and Personio see the same requests: same paths, query parameters, page size, headers and timeouts.
- Adapter results are the same, including the month filters and the 404 and empty fallbacks listed in Context.

**Non-Goals:**
- A new health concept. That comes in a separate change.
- Moving `ZepConfig`/`PersonioConfig`, `/config` or `/info`.
- Changing domain models, ports or adapter signatures.

## Decisions

### 1. Package layout inside the shared adapters

```
shared/adapter/outbound/zep/
  Zep*Adapter, Zep*Mapper     (unchanged location)
  ZepPaging                   (new, decision 2)
  client/   Zep*RestClient, AuthHeaders
  dto/      Zep* records/classes, ZepResponse
  soap/     ZepSoapProvider, ZepHourlyRateSoapClient
shared/adapter/outbound/personio/
  PersonioEmployeeAdapter, PersonioProfileMapper
  client/   PersonioEmployeesClient, PersonioAuthClient, PersonioHeadersFactory
  auth/     PersonioApiToken, PersonioClientToken, AuthResponse, AuthResponseData
  dto/      PersonioEmployeeDto, EmployeesResponse, BaseResponse, Attribute,
            ErrorResponse, TimeOffType, TimeOffTypeAttributes, AbsenceBalanceResponse,
            AbsenceConstants
```

Subpackages keep about 45 DTOs and clients from swamping the adapter folder. The alternative, a flat package, was rejected because the adapter's own classes would be hard to find. MapStruct mappers stay next to the adapters, as AGENTS.md requires. Any moved type that has no user left after the fold is deleted, not moved.

### 2. One paging helper

`ZepPaging` gets a single static method:

```
static <T> Uni<List<T>> fetchAll(IntFunction<Uni<ZepResponse<List<T>>>> pageRequest)
```

It contains the repeating/whilst/disjoint pipeline and starts at page 1. A failing page fails the result and is not logged here: every failure already reaches a boundary that logs it with the stack trace (`ApplicationExceptionMapper` for REST, the schedulers' own catch blocks), and the REST client's exception message already names the client method that failed. The legacy warn-then-rethrow only produced a WARN before the same ERROR, and a resource label parameter would just repeat that context. The receipt-attachment request drops its warn-then-rethrow for the same reason. Adapters `await().indefinitely()` where they are synchronous today and return the `Uni` where they are asynchronous today (attendance and members). Per-call recovery stays at the call site inside the lambda, for example the project-task 404 → empty page.

Alternatives considered:
- A CDI bean, rejected because it holds no state and a static helper is easier to unit-test.
- Logging failures in the helper with a resource label, as the legacy services did. Rejected because it logs every failure twice (see above).
- Paging through `Multi` per resource without a helper, rejected because that just reproduces the duplication.

### 3. Folding the services into the adapters

Each adapter injects its `@RestClient` and does the work its service did (month → range, filters, fallbacks; see the Context table). Behaviour stays the same. The `isActive(month)` filter stays a method on `ZepProjectEmployee`.

### 4. One SOAP client for the hourly rate

`ZepHourlyRateSoapClient` (`@ApplicationScoped`, `soap/`) replaces `ZepService`, `ZepServiceImpl`, `Soap` and `ZepSoapServiceImpl`. It has one method, `updateHourlyRate(String userId, double rate, String fromDate)`, with the same `MitarbeiterType`/`InternersatzType` build (`satztype=1`) and the same return-code logging. `ZepEmployeeAdapter` injects it. The `@Soap` qualifier existed only to tell two `ZepService` implementations apart, and with a single class it isn't needed. `ZepSoapProvider` keeps producing `ZepSoapPortType` with the same timeouts.

### 5. Errors

`ZepExceptionMapper` and `ZepServiceException` are deleted. `ZepAttendanceMapper` throws `IllegalStateException` with the same message, which still surfaces as a 500 through `ApplicationExceptionMapper`. The one difference is that the log line now includes the stack trace and not the request path, which is acceptable. A ZEP-specific exception type was considered and rejected: nothing catches it.

### 6. Dropping health

Delete `application/health/*` (`LivenessCheck`, `LivenessApi`, `HealthCheckUtil`, `ZepWellnessCheck`, `PersonioWellnessCheck`), `ZepLivenessRestClient`, `PersonioLivenessClient`, the `zep-health`/`personio-health` REST client entries, the `quarkus.cache` block and the `quarkus-cache` dependency. Keep `quarkus-smallrye-health`, so that `/health/live`, `/health/ready` and `/health/well` still answer `UP` and the frontend poll keeps getting 200.

### 7. Logging

Moved classes use `io.quarkus.logging.Log` instead of the injected SLF4J `Logger` (8 files), following AGENTS.md logging. Messages and levels stay the same, except the per-resource "Error retrieving … from ZEP" warnings, which are dropped (decision 2). The Personio token refresh logs nothing sensitive.

### 8. ArchUnit and AGENTS.md

- `thirdPartyIntegrationsOnlyInSharedOutboundAdapter`: replace `com.gepardec.mega.zep..` and `com.gepardec.mega.personio..` with `de.provantis.zep..` (the generated SOAP types). The moved client and DTO packages sit in `shared.adapter.outbound`, so the existing adapter isolation and dependency direction rules already keep `domain`, `application` and inbound adapters away from them.
- `outboundPortsMustBeInterfaces` only looked at `..domain..port..outbound..` (the repository ports). The ZEP, Personio and mail ports live in `..application..port..outbound..` and were not checked. The rule now covers both packages, so a supporting type such as a query object has to go into the domain model instead of next to the port (for example `ProjectTaskQuery`, which `ZepProjectTaskPort` takes).
- AGENTS.md:
  - Third-party systems paragraph and rule 10: name the libraries (generated ZEP SOAP types, Jakarta Mail, Quarkus mailer, Google clients), not legacy packages.
  - Remove the `zep/` and `personio/` rows from the legacy table.
  - Remove the "Caching" section.

## Risks / Trade-offs

- **Paging behaviour drifts while folding**, for example a page off-by-one or a lost filter. → `ZepPagingTest` covers single page, several pages, empty result and a failing page. Each adapter test is extended to cover the filter or fallback from the Context table that it absorbed. The legacy service tests are ported, not dropped.
- **REST client config keys change by accident.** → Clients keep `configKey = "zep"` / `"personio-api-v1"` and their `@ClientQueryParam`/headers. Only the Java package changes, and `application.yaml` stays unchanged except for the removed health and cache entries.
- **The generated SOAP stubs depend on the old package.** → The CXF binding generates into `de.provantis.zep` and does not refer to `com.gepardec.mega.zep`. Only `ZepSoapProvider` and the client import it.
- **Losing health signals before a replacement exists.** → Agreed with the user. Nothing displays the signals today, and no Kubernetes probe uses them.
- **A large diff.** → Commit per group (ZEP REST, SOAP, Personio, health and cleanup) so each step can be reviewed and passes `mvn test` on its own.

## Migration Plan

Code, configuration and build only. No data or API contract change. ZEP and Personio receive identical requests. Rollback is a git revert.
