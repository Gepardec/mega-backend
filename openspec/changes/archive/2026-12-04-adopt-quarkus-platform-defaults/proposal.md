# Proposal

## Why

Three pieces of legacy start-up and serialization plumbing replace what Quarkus already does, and each one has side effects nobody chose:

- `LifecycleObserver` runs Liquibase by hand after Hibernate has started, and swallows a failed migration. The app then keeps running against a half-migrated schema.
- `JacksonObjectMapperContextResolver` dates from 2020 (Quarkus 1.6). It hands every REST endpoint, and also the ZEP and Personio REST clients, a bare `new ObjectMapper()`. Its only purpose was `java.time` support and ISO dates for the old `/info` DTO, which is gone. Both are Quarkus defaults today. As a side effect, it makes request and client deserialization strict and bypasses the `quarkus.jackson` configuration.
- `MegaCronSecuritySchemaOASFilter` and a handful of legacy test helpers still sit outside the hexagon.

## What Changes

- Liquibase runs through the Quarkus extension (`quarkus.liquibase.migrate-at-start: true` in every profile) before Hibernate starts. `LifecycleObserver` is deleted. A failed migration now stops the application from starting. It's checked that a schema the observer migrated is recognized by the extension: no changeset runs again.
- `JacksonObjectMapperContextResolver` is deleted without a replacement. The REST endpoints and the REST clients use the Quarkus-configured `ObjectMapper`. **Behaviour change:** a request body with a field the contract doesn't declare is ignored instead of rejected with `400`. Dates stay ISO-8601, and durations keep their current form.
- `MegaCronSecuritySchemaOASFilter` moves unchanged to `hexagon/shared/adapter/inbound/rest`. A test now covers the served security schemes.
- Legacy test helpers go:
  - `helper/ResourceFileService`, `ResourcePath`, `ResourcePathFactory` and `ResourceFileServiceTests` are deleted, together with their dummy fixtures. `ZepProjectTaskTest` reads its fixture from the classpath, like `ZepAttendanceTest` already does.
  - `rest/probes/HealthCheckTest` moves to the root test package.
- Out of scope: error handling. The legacy exception mappers, `ValidationViolation`, `LoggerProducer` and its test stay; they belong to the error-handling work on `feature/826`. Request strictness can come back there if wanted.

## Capabilities

### New Capabilities

_None._

### Modified Capabilities

_None._ No spec covers how the application migrates its schema or how leniently it reads request bodies. The `zep-rest-integration` rule that unknown response fields are ignored stays true. The change sets `skip_specs`.

## Impact

- **Operations:** a broken migration makes the deploy fail instead of starting silently. Before deploying, check the QA and prod logs for `Initialization of the database with liquibase failed`. Such a line means a changeset that fails silently today.
- **API:** the paths, the shapes and the wire format of dates stay the same. Unknown request fields are ignored instead of rejected.
- **Code:** removes `LifecycleObserver`, `JacksonObjectMapperContextResolver` and the `application/observer` and `application/rest` packages, and moves the OAS filter. `application.yaml` gets `migrate-at-start` and the new filter class name.
- **Tests:** removes 4 helper classes and 3 dummy fixtures, moves `HealthCheckTest`, and adds tests for the OpenAPI security schemes and for lenient request bodies.
