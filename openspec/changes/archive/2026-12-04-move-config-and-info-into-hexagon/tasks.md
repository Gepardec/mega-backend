# Tasks

Write tests following the `java-junit` skill and the AGENTS.md conventions (plain Mockito for unit tests, `@QuarkusTest` with REST-Assured for endpoints, Instancio setting only the fields under test). Commit after each group, and make sure `mvn test` passes at every commit.

## 1. Move the configuration beans

- [x] 1.1 Move `ZepConfig`, `PersonioConfig`, `OAuthConfig` and `ClockProducer` to `hexagon/shared/application/configuration` unchanged (design decision 3), together with `ZepConfigTest`. Update the imports in the hexagon and its tests. Verify that `grep -rn "mega.application.configuration.\(Zep\|Personio\|OAuth\)Config\|application.producer.ClockProducer" src/` returns nothing and that `mvn test` passes.

## 2. `/config` and `/info` in the contract

- [x] 2.1 Add `GET /config` and `GET /info` to the OpenAPI contract from design decision 1: tag `Application`, `security: []`, `200`/`500`, and the schemas `ClientConfig` and `ApplicationInfo` with all fields required. Verify with `mvn generate-sources` that `ApplicationApi`, `ClientConfigDto` and `ApplicationInfoDto` are generated with the fields and types from the sketch, using `OffsetDateTime` for `buildDate` and `startedAt`.
- [x] 2.2 Change `maven.build.timestamp.format` to `yyyy-MM-dd'T'HH:mm:ss'Z'` and the `mega.info.build.date` fallback to `2007-12-03T10:15:30Z` (design decision 4). Add `BuildInfo` (`@Startup @ApplicationScoped`, reading `startedAt` from the injected `Clock` and the build date as an `Instant`, converted to UTC). Verify with `BuildInfoTest`: the build date is converted to UTC, and `startedAt` equals the fixed clock's instant.
- [x] 2.3 Add `ApplicationResource` (`@RequestScoped`, `@PermitAll`, implements `ApplicationApi`) and `ApplicationRestMapper` (MapStruct) in `hexagon/shared/adapter/inbound/rest` (design decision 2). Verify with `ApplicationResourceTest` (`@QuarkusTest`, no `@TestSecurity`):
  - `GET /config` returns `200` with the configured client id, issuer, scope, ZEP origin and Personio origin, and without `version`.
  - `GET /info` returns `200` with ISO-8601 `buildDate`/`startedAt` and without `upTime`.
  - Two `/info` calls return the same `startedAt`.
- [x] 2.4 Delete the legacy `/config` and `/info` classes in `rest/` (`ConfigResource*`, `ApplicationInfoResource*`, `ConfigDto`, `ApplicationInfoDto`) together with `ConfigDtoResourceTest`. Keep `rest/mapper/YearMonthParamConverter` and its test. Verify that `find src/main/java/com/gepardec/mega/rest -name '*.java'` lists only `YearMonthParamConverter.java` and that `mvn test` passes.

## 3. Delete the leftover legacy code

- [x] 3.1 Delete the following, together with their tests:
  - `ApplicationConfig`, `NotificationConfig`, `DurationSerializer`, `DateTimeConstants`
  - `LocaleProducer`, `ResourceBundleProducer`
  - `UnauthorizedException`, `UnauthorizedExceptionMapper`
  - the `initApplicationConfig` method in `LifecycleObserver`

  Verify that `ls -R src/main/java/com/gepardec/mega/application` lists only `LifecycleObserver`, `JacksonObjectMapperContextResolver`, the remaining exception mappers with `ValidationViolation`, `LoggerProducer`, `MegaCronSecuritySchemaOASFilter` and `YearMonthParamConverterProvider`, and that `mvn test` passes.
- [x] 3.2 Update AGENTS.md: in the legacy layer table, the `rest/` row now describes only `YearMonthParamConverter`. Remove the "No REST→Repository" convention. Verify that AGENTS.md no longer describes `rest/` as holding REST resources.

## 4. Code hygiene

- [x] 4.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes.
