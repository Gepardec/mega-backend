# Design

## Context

See proposal.md for the motivation. Current state:

- **Liquibase.** `quarkus-liquibase` is a dependency, and `quarkus.liquibase.change-log` is `db/changelog-master.xml`. The changelog uses 31 explicit `include`s and no `includeAll`. Only `%test` sets `migrate-at-start: true`, together with Hibernate `drop-and-create`. In the default and dev profiles, the schema is migrated only by `LifecycleObserver.initDatabase`. On `StartupEvent`, after Hibernate has started, it calls `liquibase.update(new Contexts())` with a `ClassLoaderResourceAccessor`. Any exception is logged at ERROR and swallowed. `mega-backend-ci` sets no Liquibase override.
- **Changeset identity, checked by hand.** The schema was dropped and then migrated by the observer. After that, the observer was removed and `migrate-at-start` set. The application started, and no changeset ran again. The extension and the observer record the same `filename`.
- **Jackson.** `JacksonObjectMapperContextResolver` is a `@Provider ContextResolver<ObjectMapper>` without `@ConstrainedTo`. It is added in `21f7f22d` (2020, Quarkus 1.6, together with the old `/info`). It returns `new ObjectMapper()` with `JavaTimeModule` and `WRITE_DATES_AS_TIMESTAMPS` disabled. Because it is global, it also deserializes ZEP and Personio responses. The Quarkus-configured mapper already registers the Java time module, writes ISO dates and ignores unknown properties. Both write durations as timestamps (the Jackson 2 default). No REST DTO and no ZEP/Personio DTO carries a `Duration`.
- **Client DTOs.** All ZEP and Personio response DTOs declare `@JsonIgnoreProperties(ignoreUnknown = true)`. The exceptions are `ZepEmployeeReleaseDateUpdate` (a request body), `AbsenceConstants`, and the two Personio token holders, which are not deserialized.
- **OAS filter.** `mp.openapi.filter` names `com.gepardec.mega.application.filter.MegaCronSecuritySchemaOASFilter`. It fills the `mega-cron` client-credentials token URL and the `bearerAuth` authorization-code flow from `mega.oauth.issuer` and `mega.oauth.scope`. It has no test.
- **Test helpers.**
  - `ResourceFileService` (with a `@ResourcePath` qualifier producer) is used by `ZepProjectTaskTest` alone, and its own test reads `_test` and `_dirtest/*` dummy files.
  - `ZepAttendanceTest` already reads fixtures with `getResourceAsStream`.
  - `HealthCheckTest` sits in `rest/probes`, a package that no longer exists in main.

## Goals / Non-Goals

**Goals:**
- Outside the hexagon, only the error-handling classes remain: the four legacy exception mappers, `ValidationViolation` and `LoggerProducer`.

**Non-Goals:**
- Error responses, exception mappers and request strictness (`feature/826`).
- Liquibase contexts or labels, or changes to the changelogs themselves.
- Changing `quarkus.jackson.*` settings.

## Decisions

### 1. `migrate-at-start` in every profile

`quarkus.liquibase.migrate-at-start: true` moves to the global section, and the `%test` duplicate is removed. `LifecycleObserver` is deleted, and the `application/observer` package with it. The extension migrates before Hibernate and before any `StartupEvent` observer or scheduler, so start-up order improves too. `validate-on-migrate` stays at its default (on), as `liquibase.update` validated before.

Alternative considered: keep the observer but rethrow on failure. Rejected because it keeps the hand-written runner and the late start-up position, to get what the extension already does.

### 2. Delete the resolver, no replacement

`JacksonObjectMapperContextResolver` is deleted, and the `application/rest/provider` package with it. The server and the clients then use the Quarkus-configured `ObjectMapper`.

| | Before | After |
|---|---|---|
| Unknown field in a request body | rejected, `400` | ignored |
| Unknown field in a ZEP/Personio response | ignored (per-DTO annotation) | ignored (default) |
| Dates, `YearMonth` | ISO strings | ISO strings |
| `quarkus.jackson.*`, `ObjectMapperCustomizer` | bypassed | applied |

Alternatives considered:
- A server-only strict resolver (`@ConstrainedTo(SERVER)`, a copy of the CDI mapper with `FAIL_ON_UNKNOWN_PROPERTIES`), as on `feature/826`. Rejected for now: the strictness was never chosen here, it came with the bare mapper. How strictly input is rejected, and with which body, belongs to the error-handling work.
- `quarkus.jackson.fail-on-unknown-properties: true`. Rejected because it also makes the REST clients strict.

### 3. OAS filter in the shared inbound REST package

`MegaCronSecuritySchemaOASFilter` moves unchanged to `hexagon/shared/adapter/inbound/rest`, and `mp.openapi.filter` follows. It documents the inbound API, so it belongs to the inbound adapter. It reads only configuration, so it depends on no other layer.

### 4. Test leftovers

- `ZepProjectTaskTest` reads `/zep/rest/testresponses/projects/08_projectTask.json` with `getResourceAsStream`, like `ZepAttendanceTest`. It keeps deserializing with the injected CDI `ObjectMapper`. That is now the same mapper the ZEP client uses, so the test checks the real configuration.
- The `helper` package (4 classes) and the dummy fixtures `_test`, `_dirtest/_test1` and `_dirtest/_test2` are deleted.
- `HealthCheckTest` moves to `com.gepardec.mega`. The co-location ArchUnit rule only covers hexagon tests. The test still guards the `200 UP` of `/health/well`, which the frontend polls.

## Risks / Trade-offs

- **A changeset that fails silently today makes the deploy fail.** → Wanted behaviour. Before deploying, search the QA and prod logs for `Initialization of the database with liquibase failed`, and fix any changeset it names first.
- **The extension records changesets under different filenames and re-runs them.** → Ruled out by hand: an observer-migrated schema was accepted by the extension without running anything. The `%test` profile keeps covering the extension path in CI.
- **A client relied on a `400` for a misspelled field.** → The only client is mega-frontend-v2, generated from the contract, so it doesn't send undeclared fields. A resource test pins the lenient behaviour, so that turning strictness back on is a deliberate step.
- **The Quarkus mapper serializes something differently from the bare mapper.** → The only differences are extra modules (Jdk8, parameter names) and the honoured `quarkus.jackson` config, which sets nothing here. The existing resource tests assert the date, `YearMonth` and enum forms of the responses.

## Migration Plan

1. Check the QA and prod logs for silent Liquibase failures (see Risks).
2. Deploy. On start, Liquibase finds every changeset applied and runs nothing.
3. Rollback: revert the commit. The old observer then migrates as before, and the schema is unchanged.
