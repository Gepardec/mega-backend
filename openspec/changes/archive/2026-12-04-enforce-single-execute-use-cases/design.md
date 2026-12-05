# Design

## Context

See proposal.md for why this change exists. Current state of the 37 `*UseCase` interfaces:

- 35 declare one method under a name of their own (`complete`, `sync`, `getOverview`, `findById`, ...).
- `CreateMonthEndClarificationUseCase` declares a default 5-argument `create`, which delegates to a 6-argument `create` that also takes a `SourceSystem`. Only the default form is called, from `MonthEndResource`. ZEP clarifications don't use this port: `PersistZepClarificationService` builds them with `SourceSystem.ZEP` directly on the domain model.
- `GetActiveUsersUseCase` declares `getActiveUsers()` and `getActiveUsers(YearMonth)`, which serve two callers with different months:

```
UserResource (REST, 2 endpoints)  -> getActiveUsers()       service derives now(clock) - 1 month
AbsentEmployeeMonthEndScheduler   -> getActiveUsers(month)  scheduler passes YearMonth.now(clock)
```

No service that implements a use case has a public method besides its constructor and the `@Override`d port method. The implementation-side rule already passes today.

## Goals / Non-Goals

**Goals:**
- Every use case port and implementation has a single `execute` entry point, enforced by ArchUnit.
- Resolve the two multi-method ports so that each port expresses one intent.

**Non-Goals:**
- Introducing command or query records as `execute` parameters. Loose parameter lists stay as they are.
- Moving the scheduler's `YearMonth.now(clock)` into a service. That is a separate concern.
- Renaming use case interfaces, services or the fields that inject them.

## Decisions

### D1: The method name is `execute`, the meaning lives in the interface and field name

Call sites read `syncUsersUseCase.execute()`. Inbound adapters already inject use cases into descriptive fields, so no information is lost at the call site.
*Alternative*: allow any single method name. That only enforces "one method" and leaves the naming drift in place. Rejected, because a uniform name is what lets the rule be checked by name rather than by count alone.

### D2: Split `GetActiveUsersUseCase` by intent

- `GetActiveUsersUseCase.execute()`: users active in the previous month. The month is derived in `GetActiveUsersService` from the injected `Clock`, as it is today. It is called by `UserResource`.
- New `GetUsersActiveInMonthUseCase.execute(YearMonth month)`, implemented by a new `GetUsersActiveInMonthService` in `user/application`. It holds the repository query and the sorting by display name, then id. It is called by `AbsentEmployeeMonthEndScheduler`.

`GetActiveUsersService` must not call the new use case (rule 5). Both services use `UserRepository.findActiveIn` directly. The sort comparator is either duplicated or moved to a small helper in the `user` domain or application package. Prefer the domain, for example a static comparator on `User` or a method next to it, if the ordering is a domain rule. Otherwise use a package-private helper in `user/application`.

*Alternatives*:
- `execute(YearMonth)` with `UserResource` computing `now - 1`. Rejected, because the date would be derived in the adapter and not in the service.
- `execute(Optional<YearMonth>)`. Rejected, because it is the same overload in disguise.

### D3: Remove the `SourceSystem` parameter from `CreateMonthEndClarificationUseCase`

The port becomes `execute(YearMonth month, ProjectId projectId, UserId subjectEmployeeId, UserId actorId, String text)`. `CreateMonthEndClarificationService` sets `SourceSystem.MEGA` itself. No caller passes another source, and ZEP clarifications have their own path.

### D4: Two ArchUnit rules with custom conditions

1. **Port rule**: classes that reside in `..hexagon..application..port..inbound..` and are interfaces should satisfy a condition that checks `JavaClass.getMethods()`, which returns declared methods only, not inherited ones. The condition fails unless there is exactly one method, it is named `execute`, and it is neither static nor default (non-abstract on an interface).
2. **Implementation rule**: classes matching the existing `IMPLEMENTS_USE_CASE_INTERFACE` predicate should satisfy a condition that collects `getMethods()` filtered to public, excluding `SYNTHETIC` and `BRIDGE` modifiers. The condition fails unless every remaining method is named `execute`. Constructors are not in `getMethods()`.

Both rules report each offending method by name, so a violation points straight at the code.

*Alternative*: `methods().that().areDeclaredInClassesThat(...).should().haveName("execute")`. This catches wrong names but not a second `execute` overload. Counting needs a class-level condition, so the custom condition covers both.

## Risks / Trade-offs

- [Rename touches about 160 test call sites and all inbound adapters] → Rename the interface method with IDE refactoring, which updates implementations and callers together. The work is mechanical, and compiling and running the tests catches misses.
- [Generic `execute` reads worse in stack traces and Mockito stubs] → Accepted. The class or field name disambiguates.
- [Quarkus or CDI may generate public methods on beans] → ArchUnit imports only compiled sources (`DO_NOT_INCLUDE_JARS`), and Quarkus's generated subclasses are not in `target/classes` under the hexagon package. If they appear, the synthetic filter or a generated-class filter handles them.
- [Sorting logic split across two services] → Mitigated by D2's shared helper.

## Migration Plan

This is a pure refactoring with no runtime behavior change, so no deployment steps are needed. To roll back, revert the commit.
