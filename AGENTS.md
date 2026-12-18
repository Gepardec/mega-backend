# AGENTS.md

Quarkus backend for MEGA. Its only API consumer is the Angular app `Gepardec/mega-frontend-v2`.

Structure, naming and layering are checked by tests: when one fails, its `because` text gives the rule. This file holds what no tool checks.

## IntelliJ first

IntelliJ has this project and the frontend open. Work through its MCP tools (`mcp__idea__*`) and use the shell only for what they cannot do:

- **Navigate and read**: `search_symbol`, `search_text`, `search_regex`, `search_file`, `read_file`, `get_symbol_info`, `analyze_calls`.
- **Change**: `rename_refactoring` for any rename, so every usage follows; `reformat_file` and `optimize_imports` on files you edited.
- **Check**: `get_file_problems` on every file you edited, then `build_project`.
- **Run** with `execute_run_configuration`:
  - `mega-backend`: the Quarkus app in dev mode.
  - `start`: the Angular app.
  - `All Tests`: the whole test suite.
  - A single test class or method: find its run point with `get_run_configurations` and the test file's path.
- **Debug**: the `xdebug_*` tools, on a run configuration started with `xdebug_start_debugger_session`.

## Skills

- Application code under `com.gepardec.mega`: invoke `clean-ddd-hexagonal` first.
- Tests: invoke `java-junit` first.
- Commits, and preparing a branch for merge: invoke `mega-commits` first.

## Topics are not bounded contexts

`user`, `project`, `worktime`, `monthend`, `expense` and `notification` organise one application. A topic uses another topic's domain model, repositories and outbound ports directly; it gets no port, adapter or projection that only copies another topic's data.

A port to ZEP, Personio or a mail server lives in the topic whose domain types it returns or accepts. Its implementation, with the REST/SOAP clients and DTOs it needs, lives in `shared/adapter/outbound/{zep,personio,mail}`.

`shared` holds cross-topic domain types and utilities, cross-topic inbound adapters, and all third-party adapters.

## REST API

The API is designed in `src/main/resources/openapi/` and generated into `com.gepardec.mega.generated.api` interfaces and `*Dto` models. Change the API in the YAML, then implement the regenerated interface in the topic's `adapter/inbound/rest`. The frontend picks up a change with its `api:sync` run configuration, which reads the bundle from a backend build.

## Use case input

A use case's `Query` only reads; its `Command` may change state.

## Errors

Every failure is a `DomainException` carrying a constant of the shared `ErrorCode` enum (`shared/domain/error`): one code per reason, across all topics. The shared mapper in `shared/adapter/inbound/rest` renders it as `application/problem+json`; a resource needs no error handling of its own.

## Mapping

Every object mapping is a MapStruct mapper, declared `@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA)` and placed next to the adapter it serves:

- domain ↔ JPA entity: the topic's `adapter/outbound`
- domain ↔ third-party DTO: `shared/adapter/outbound/{zep,personio,mail}`
- domain ↔ REST DTO: the topic's `adapter/inbound/rest`

An adapter builds a use case's `Command` or `Query` with its constructor; a mapper covers only the request DTOs inside it, such as list elements.

Express transformations with `@Mapping`; a `default` method is for what annotations cannot express.

Mappers compose: reuse another mapper through `uses` and let MapStruct chain methods across hops. A method with the same signature as one in a used mapper silently replaces it. A value that no source property holds comes from a `default` helper that returns a domain type, so MapStruct chains the rest; `expression` strings are not type-checked.

## Time

Code gets "now" from an injected `java.time.Clock` (`LocalDate.now(clock)`), so tests can fix the time.

## Logging

Log through the static `io.quarkus.logging.Log` with format methods (`Log.debugf("Loading employee %s", id)`).

- `INFO`: every outgoing call to ZEP, Personio or Gmail, and each scheduled job's start and finish with an outcome summary.
- `DEBUG`: cache loads and misses.
- `ERROR`: always with the exception.

Log identifiers only: tokens, passwords and personal data stay out of logs.

## Tests

- Unit tests: plain JUnit 5 with `@Mock` and `@InjectMocks`, no CDI container.
- Integration and REST tests: `@QuarkusTest` against H2, `@InjectMock` for mocks, REST-Assured for HTTP.
- Test data: Instancio (`Instancio.create(Foo.class)`, `Instancio.of(Foo.class).set(...)`). `.set()` only a field the test asserts on, a field the code under test branches or filters on (a date that must fall in the queried month), or the null value a test is about. Instancio generates everything else, so a `.set()` that would still pass with a random value goes.
- Time: pass a fixed `Clock`.

## Before committing

CI fails on OpenRewrite drift: run `mvn rewrite:run` and include its changes (details in `README.md`). Commit after every OpenSpec phase (propose, apply, verify, archive) and after every other change; artifacts and code that belong together share one commit. Pushing is left to the user.
