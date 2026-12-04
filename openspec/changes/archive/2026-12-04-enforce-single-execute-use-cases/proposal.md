# Proposal

## Why

Use case contracts name their single operation freely (`complete`, `sync`, `getOverview`, `findById`, ...), and two of them carry overloads or default methods that bundle several intents into one port. A uniform `execute()` contract makes each use case one intent with one entry point, and an ArchUnit rule keeps it that way.

## What Changes

- Every inbound port (`*UseCase` interface) declares exactly one method, named `execute`. No overloads, default or static methods.
- Every class implementing a use case exposes `execute` as its only public method (constructors aside).
- Both rules are enforced by new tests in `HexagonalArchitectureTest`.
- The single method of 35 use cases is renamed to `execute`, keeping its loose parameter list. Callers in inbound adapters and tests are updated.
- `CreateMonthEndClarificationUseCase` loses its `SourceSystem` overload. Only the MEGA path uses this port, so the service sets `SourceSystem.MEGA` itself.
- `GetActiveUsersUseCase` is split by intent:
  - `GetActiveUsersUseCase.execute()` returns the users active in the previous month, derived in the service (REST caller).
  - A new `GetUsersActiveInMonthUseCase.execute(YearMonth)` returns the users active in a given month (absent-employee scheduler).

No REST, persistence or scheduling behavior changes.

## Capabilities

### New Capabilities

_None._

### Modified Capabilities

- `hexagon-layer-constraints`: adds a requirement that every use case has a single public `execute` method, on both the port and its implementation.

The `user-*` and `monthend-*` specs were reviewed. Their observable behavior is unchanged, so they need no deltas.

## Impact

- `src/main/java/com/gepardec/mega/hexagon/**/application/port/inbound/*UseCase.java`: all 37 interfaces, plus one new one.
- The matching `*Service` classes in `**/application/`, plus one new service.
- Inbound adapters that call use cases (REST resources, schedulers, webhook/cron resources).
- Tests that stub or call use cases (about 160 call sites) and the service unit tests.
- `src/test/java/com/gepardec/mega/hexagon/HexagonalArchitectureTest.java`: two new rules.
- `AGENTS.md`: add the convention to rule 4 (Ports).
