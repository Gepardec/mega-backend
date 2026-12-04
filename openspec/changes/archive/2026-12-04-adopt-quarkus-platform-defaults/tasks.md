# Tasks

Write tests following the `java-junit` skill and the AGENTS.md conventions (`@QuarkusTest` with REST-Assured for endpoints, Instancio setting only the fields under test). Commit after each group, and make sure `mvn test` passes at every commit.

## 1. Liquibase through the extension

- [x] 1.1 Set `quarkus.liquibase.migrate-at-start: true` in the global section of `application.yaml`, and remove the `%test` duplicate. Delete `LifecycleObserver` and the `application/observer` package (design decision 1). Verify that `mvn test` passes and that `mvn quarkus:dev` starts against an already migrated local database, running no changeset (the log shows no applied changesets).

## 2. Quarkus default ObjectMapper

- [x] 2.1 Delete `JacksonObjectMapperContextResolver` and the `application/rest/provider` package (design decision 2). Add a resource test that posts a request body with an extra, undeclared field to an existing write endpoint and expects the same success status as without that field. Verify that the new test and all existing resource tests pass, including their date and `YearMonth` assertions, and that the ZEP/Personio DTO tests pass.

## 3. OpenAPI filter

- [x] 3.1 Move `MegaCronSecuritySchemaOASFilter` to `hexagon/shared/adapter/inbound/rest` and update `mp.openapi.filter` (design decision 3). Verify with `MegaCronSecuritySchemaOASFilterTest` (`@QuarkusTest`, `/q/openapi?format=json`):
  - the `mega-cron` client-credentials token URL is `mega.oauth.issuer` + `/protocol/openid-connect/token`;
  - the `bearerAuth` authorization-code flow has the issuer's authorization and token URLs, and one scope per entry of `mega.oauth.scope`.

## 4. Test leftovers

- [x] 4.1 Switch `ZepProjectTaskTest` to read its fixture with `getResourceAsStream` (design decision 4). Delete the `helper` test package and the fixtures `_test`, `_dirtest/_test1` and `_dirtest/_test2`. Verify that `ZepProjectTaskTest` passes and that `grep -rn "com.gepardec.mega.helper" src/test` returns nothing.
- [x] 4.2 Move `HealthCheckTest` to `com.gepardec.mega`. Verify that it passes and that `src/test/java/com/gepardec/mega/rest` no longer exists.
- [x] 4.3 Verify that `find src/main/java/com/gepardec/mega -name '*.java' -not -path '*/hexagon/*'` lists only the four legacy exception mappers, `ValidationViolation` and `LoggerProducer`.

## 5. Docs

- [x] 5.1 Update the legacy section of AGENTS.md so that it describes only what is left outside the hexagon:
  - Remove the `db/`, `service/` and `notification/` rows; those packages are already gone.
  - The `application/` row covers only the remaining error mappers and `LoggerProducer`, which `feature/826` removes.
  - The Persistence notes say that Liquibase migrates at start through the Quarkus extension.

  Verify that every package AGENTS.md names under "Architecture (Legacy)" exists in `src/main/java/com/gepardec/mega`.

## 6. Code hygiene

- [x] 6.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes.
