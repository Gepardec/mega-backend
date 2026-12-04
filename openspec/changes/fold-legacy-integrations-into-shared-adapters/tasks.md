# Tasks

Write tests following the `java-junit` skill and the AGENTS.md conventions (plain Mockito for adapter tests, Instancio, setting only the fields under test). Commit after each group, and make sure `mvn test` passes at every commit.

## 1. ZEP REST: move clients and DTOs, fold the services

- [x] 1.1 Move `zep/rest/client/*` (except `ZepLivenessRestClient`) to `shared/adapter/outbound/zep/client` and `zep/rest/dto/*` to `shared/adapter/outbound/zep/dto`, together with their tests (`AuthHeadersTest`, the DTO tests and the `ResourceFileServiceTests` fixture helper, if still used). Keep config keys, `@ClientQueryParam` and headers unchanged. Verify that `mvn test` passes.
- [x] 1.2 Add `ZepPaging.fetchAll` (design decision 2). Verify with `ZepPagingTest`: one page; several pages are concatenated in order; an empty result; a failing page propagates its error and logs a warning.
- [x] 1.3 Fold `AttendanceService` into `ZepAttendanceAdapter` and `ProjectService` into `ZepProjectAdapter`/`ZepProjectTaskAdapter`, including the sync and async variants, the `isActive(month)` filter and the task 404 → empty fallback. Port the matching cases from `AttendanceServiceTest` and `ProjectServiceTest` into the adapter tests (plain Mockito on the clients). Verify that those adapter tests pass.
- [x] 1.4 Fold `EmployeeService` and `EmploymentPeriodService` into `ZepEmployeeAdapter`, `AbsenceService` into `ZepAbsenceAdapter` (month overlap filter), `MealService` into `ZepMealEntryAdapter` (month filter), `ReceiptService` into `ZepReceiptAdapter` (date range, attachment fallbacks), and `RegularWorkingTimesService` into `ZepRegularWorkingTimesAdapter`. Port the matching service-test cases into the adapter tests. Verify that those adapter tests pass.
- [x] 1.5 Delete `zep/rest/service/*` and their tests, plus `src/test/java/.../zep/rest/ratelimit` if it is empty. Verify that `grep -r "zep.rest.service\|zep.rest.client\|zep.rest.dto" src/` returns nothing and that `mvn test` passes.

## 2. ZEP SOAP and errors

- [x] 2.1 Move `ZepSoapProvider` to `shared/adapter/outbound/zep/soap`, and replace `ZepService`, `ZepServiceImpl`, `Soap` and `ZepSoapServiceImpl` with `ZepHourlyRateSoapClient` (design decision 4). Switch `ZepEmployeeAdapter` to it. Port `ZepServiceImplTest` to `ZepHourlyRateSoapClientTest`, asserting the request built for `ZepSoapPortType` (user, rate, start date, `satztype=1`, auth header). Verify that the test and `ZepEmployeeAdapterTest` pass.
- [x] 2.2 Delete `ZepServiceException`, `ZepExceptionMapper` and `ZepExceptionMapperTest`. Make `ZepAttendanceMapper` throw `IllegalStateException` with the same message, and update `ZepAttendanceMapperTest`. Verify that `grep -r "com.gepardec.mega.zep" src/` returns nothing and that `mvn test` passes.

## 3. Personio

- [x] 3.1 Move the Personio clients, headers factory, auth/token types and DTOs into `shared/adapter/outbound/personio/{client,auth,dto}` (design decision 1), with `PersonioHeadersFactoryTest`. Delete any type that has no user left. Verify that `grep -r "com.gepardec.mega.personio" src/` returns nothing and that `PersonioEmployeeAdapterTest` and `PersonioHeadersFactoryTest` pass.

## 4. Drop health, logging, guardrails and docs

- [ ] 4.1 Delete `application/health/*`, `ZepLivenessRestClient`, `PersonioLivenessClient`, the `zep-health`/`personio-health` REST client entries and the `quarkus.cache` block in `application.yaml`, and the `quarkus-cache` dependency in `pom.xml` (design decision 6). Verify that `mvn test` passes and that `GET /health/well` answers 200 `UP` in `mvn quarkus:dev`.
- [ ] 4.2 Replace the injected `Logger` with `io.quarkus.logging.Log` in all moved classes, keeping messages and levels. Verify that `grep -rn "org.slf4j.Logger" src/main/java/com/gepardec/mega/hexagon/shared/adapter/outbound` returns nothing.
- [ ] 4.3 Update `thirdPartyIntegrationsOnlyInSharedOutboundAdapter` (drop the legacy package names, add `de.provantis.zep..`) and AGENTS.md: the third-party paragraph, rule 10, the legacy table rows for `zep/` and `personio/`, and the "Caching" section (design decision 8). Verify that `mvn test -Dtest=HexagonalArchitectureTest` passes and that AGENTS.md no longer mentions `com.gepardec.mega.zep`, `com.gepardec.mega.personio` or the liveness caches.

## 5. Code hygiene

- [ ] 5.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes.
