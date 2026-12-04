# AGENTS.md

This file provides guidance to Coding Agents when working with code in this repository.

## Commands

```bash
# Development mode (hot reload)
mvn quarkus:dev

# Build and run all tests
mvn clean package

# Run all tests without building JAR
mvn test

# Run a single test class
mvn test -Dtest=HexagonalArchitectureTest

# Run a single test method
mvn test -Dtest=HexagonalArchitectureTest#domainMustNotDependOnApplicationLayer
```

## New Hexagonal Backend

The active development goal is to implement a **new backend** in the `com.gepardec.mega.hexagon` package that strictly follows DDD + Hexagonal (Ports & Adapters) design principles — separate from the legacy `com.gepardec.mega` code.

When working on anything in `com.gepardec.mega.hexagon`, always invoke the **`clean-ddd-hexagonal`** skill first for design guidance, pattern references, and layer conventions.

### Hexagon structure
- **Topics** — `user`, `project`, `worktime`, `monthend`, `expense` and `notification` each contain `domain`, `application` and `adapter` packages. Topics organise the code; they are not bounded contexts.
- **One application** — a topic may use another topic's domain model, repositories and outbound ports directly. Don't add ports, adapters or projection types that only copy another topic's data.
- **`shared`** — cross-topic domain types and utilities, cross-topic inbound adapters, and all third-party adapters.
- **Third-party systems** — a port to ZEP, Personio or a mail server stays in the topic whose domain types it returns or accepts. Its implementation lives in `shared/adapter/outbound/{zep,personio,mail}`, the only place allowed to use the legacy `com.gepardec.mega.zep`/`personio` code, Jakarta Mail or the Quarkus mailer.
- **Use cases** — only inbound adapters call use cases. Application services reuse repositories, outbound ports and domain logic instead of calling another use case.

### Architectural rules (enforced by `HexagonalArchitectureTest.java`)
1. **Dependency direction** — `domain` must not depend on `application` or `adapter`; `application` must not depend on `adapter`
2. **Adapter isolation** — inbound and outbound adapters must not depend on each other
3. **Domain models** — must be records, enums or interfaces, with no JPA annotations
4. **Ports** — inbound port interfaces end with `UseCase` (non-interfaces there must be records); outbound ports must be interfaces
5. **Application services** — end with `Service`, are `@ApplicationScoped` and `@Transactional`, and do not call `*UseCase` interfaces
6. **Transactions** — `@Transactional` is allowed only in the `application` layer, never on adapter or domain classes or methods
7. **JPA entities** — live in the outbound adapter and end with `Entity`; Panache repositories live in the outbound adapter
8. **Persistence privacy** — `*Entity` and `*PanacheRepository` classes are used only from their own package; other code goes through the repository port
9. **MapStruct mappers** — live in an `adapter` package
10. **Third-party integrations** — only `shared/adapter/outbound` may depend on `com.gepardec.mega.zep`, `com.gepardec.mega.personio`, `jakarta.mail` or `io.quarkus.mailer`
11. **Test placement** — a test class sits in the same package as the class it tests

## Architecture (Legacy)

This is a **Quarkus 3** microservice (JDK 21) following a **layered architecture** with DDD-inspired domain isolation. The main package is `com.gepardec.mega`.

### Layer structure (strict dependency direction: rest → service → db)

| Package | Role |
|---|---|
| `db/` | JPA entities (Hibernate Panache), repositories, entity↔domain mappers |
| `service/` | Business logic — interfaces in `api/`, implementations in `impl/` |
| `rest/` | REST resources — interfaces in `api/`, implementations in `impl/`, DTOs in `model/` |
| `application/` | Cross-cutting: config, CDI producers, interceptors, health checks, scheduling |
| `zep/` | ZEP timesheet system integration (SOAP/REST, includes WSDL-generated classes) |
| `personio/` | Personio HR system integration |
| `notification/` | Email notifications via Gmail API/SMTP |

### Key architectural rules (conventions — no longer enforced by a test)
1. **No REST→Repository** — REST classes must use the service layer, not repositories directly
2. **Entity naming** — all JPA entities in `db/` must have the `Entity` suffix

### Persistence
- Hibernate ORM with **Quarkus Panache** — repositories extend `PanacheRepository<T>`
- PostgreSQL in production/dev; H2 (PostgreSQL mode) in tests
- Schema managed via **Liquibase** (YAML changelogs in `src/main/resources/db/`)
- Services are `@ApplicationScoped` + `@Transactional`

### Testing
- `@QuarkusTest` for integration tests (CDI container, real DB via H2)
- Mockito (`@InjectMock`, `@InjectSpy`) for unit tests
- REST-Assured for HTTP endpoint tests
- Test profile (`%test`) uses H2, disables scheduler, mocks mailer

### External integrations
- **ZEP** — timesheet system via SOAP (CXF-generated) and REST clients
- **Personio** — HR system via REST (OAuth2)
- **Google Workspace** — Gmail API for mail receive/send, OAuth2 credentials via CDI producer
- **Keycloak/OIDC** — authentication (`application/configuration/` holds all OAuth config)

### Caching
Caffeine cache configured for the ZEP and Personio liveness checks (see `application.yaml`).

## Mapping

Always use **MapStruct** for object mapping (entity↔domain, domain↔DTO, etc.). Never write manual mapping code.
- Declare mappers as `@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA)` so they are Jakarta CDI beans
- Mappers are **infrastructure adapters** — place them co-located with the adapter they serve:
  - Domain ↔ JPA entity: inside the topic's `adapter/outbound/` (next to the repository adapter)
  - Domain ↔ third-party DTO: inside `shared/adapter/outbound/{zep,personio,mail}/` (next to the third-party adapter)
  - Domain ↔ REST DTO: inside the topic's `adapter/inbound/rest/` (next to the REST resource)
- Prefer `@Mapping` annotations over custom `default` methods; only add `default` methods when the transformation cannot be expressed declaratively

## Logging

Use `io.quarkus.logging.Log` (static logger, no field declaration needed). Log at appropriate levels:
- `INFO` — significant lifecycle events (service startup, scheduled job execution, external system calls)
- `WARN` — recoverable issues, unexpected-but-handled states
- `ERROR` — failures that impact functionality (always include the exception)
- `DEBUG` — internal flow details useful for troubleshooting (not logged in production by default)

Guidelines:
- Log at service boundaries: incoming REST requests are handled by Quarkus automatically; log outgoing calls to ZEP, Personio, Gmail, etc.
- Log when scheduled jobs start and finish (with outcome summary)
- Log cache misses/loads only at `DEBUG`
- Do not log sensitive data (tokens, passwords, personal data)
- Prefer structured messages over string concatenation: `Log.debugf("Loading employee %s", id)` etc.

## Testing

When writing tests, always invoke the **`java-junit`** skill for conventions and patterns.

Project-specific additions:
- **Unit tests** — plain JUnit 5 + Mockito, no CDI container
- **Integration tests** — `@QuarkusTest` with H2 (PostgreSQL mode), real CDI, real DB
- **REST tests** — `@QuarkusTest` + REST-Assured for HTTP endpoint assertions
- Use `@InjectMock` (Quarkus CDI mock) in `@QuarkusTest`; use plain `@Mock` + `@InjectMocks` in unit tests
- Use **Instancio** to create test object instances — prefer `Instancio.create(Foo.class)` over manual construction; use `Instancio.of(Foo.class).set(...)` to customise specific fields