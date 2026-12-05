# Design

## Context

See proposal.md for the motivation. Current state:

- `src/main/java/com/gepardec/mega` and `src/test/java/com/gepardec/mega` contain only `hexagon/` (plus `HealthCheckTest` at the test root). There is nothing else at `com.gepardec.mega.*`, so the move has no name collisions.
- The package name also appears as text in places the compiler does not check:
  - `pom.xml`: OpenAPI generator `apiPackage` / `modelPackage` (`com.gepardec.mega.hexagon.generated.{api,model}`)
  - `application.yaml`: `mp.openapi.filter` names `…hexagon.shared.adapter.inbound.rest.MegaCronSecuritySchemaOASFilter`
  - `HexagonalArchitectureTest`: `importPackages("com.gepardec.mega.hexagon")` and about 40 `"..hexagon..<layer>.."` patterns
  - `ResourceParameterNamesTest`: `GENERATED_API_PACKAGE` and `importPackages`
- Liquibase includes `db/changelog/hexagon/001…017`. Liquibase stores each applied changeset's file path in `DATABASECHANGELOG.FILENAME`, and the path is part of the changeset identity.
- Neither the deployment configuration (`mega-backend-ci`) nor the frontend references the package.

## Goals / Non-Goals

**Goals:**
- After the change, no Java package, configuration value or test pattern contains `hexagon`. The only exceptions are the Liquibase files and the names that describe the architectural style.
- The move is a pure rename: a reviewer can trust the large diff because it holds no logic changes.
- The architecture rules keep checking the same classes as before.

**Non-Goals:**
- Renaming the `hexagon-*` capabilities, `HexagonalArchitectureTest` or the `clean-ddd-hexagonal` skill. "Hexagon" names the architectural style, which still applies.
- Removing every Java type name from the specs. The cleanup covers package locations and legacy references; type names that specs use as domain vocabulary stay.
- Touching archived changes.

## Decisions

### D1: Move with `git mv` + text replacement in one mechanical commit

Move `src/{main,test}/java/com/gepardec/mega/hexagon/*` one level up with `git mv`. Then replace `com.gepardec.mega.hexagon.` with `com.gepardec.mega.` in every `.java` file and in the two configuration files. Commit that on its own, before any docs or spec edits, so the commit has only renames and the one-line replacement. Git's rename detection then keeps `git log --follow` and blame working.

Alternatives: IntelliJ "Move package" does the same but is harder to reproduce and review. OpenRewrite `ChangePackage` (recursive) moves files and fixes imports, but leaves the pom, YAML and ArchUnit patterns alone, so it still needs the manual pass. Plain text replacement is the smallest tool that covers everything.

### D2: Leave the Liquibase changelogs where they are

Moving `db/changelog/hexagon/*.yaml` would change the stored file path. Liquibase would then treat every changeset as new and re-run `createTable` on existing databases, which fails at startup. The folder and the `hexagon-…` changeset ids stay, and new changelogs keep going into the same folder.

Alternative: move the files and pin each one with `logicalFilePath` set to its old path. That works, but it touches 17 files and adds a confusing attribute only to rename a folder.

### D3: Anchor ArchUnit patterns at the root package

`"..hexagon..domain.."` becomes `"com.gepardec.mega..domain.."`, `"..hexagon.."` becomes `"com.gepardec.mega.."`, and `importPackages` uses `com.gepardec.mega`. An anchored pattern documents the scope and cannot accidentally match a library package that has a `domain` segment.

The generated OpenAPI packages (`com.gepardec.mega.generated.*`) now fall inside `"com.gepardec.mega.."`. They were already inside `"..hexagon.."` before, so every rule covers the same set of classes.

No `archunit.properties` exists, so ArchUnit's default "fail when a rule's `that()` matches no classes" applies. A pattern that no longer matches anything would therefore fail instead of passing silently. The test suite is the check.

### D4: Lock the OpenAPI filter wiring with a test assertion

The filter class name in `application.yaml` is only resolved at runtime. If it were wrong, the build would stay green and only the published OpenAPI document would lose the OAuth2 URLs the filter adds. `OpenApiDocumentTest` gains an assertion that the OAuth2 security scheme in `/openapi` carries the token URL the filter builds (ending in `/protocol/openid-connect/token`). That catches this rename and any later one.

### D5: Specs describe layers instead of packages

Package patterns and paths are replaced by layer vocabulary: "domain layer", "application layer", "inbound port", "outbound adapter", "shared kernel". OpenSpec cannot rename a scenario inside a MODIFIED requirement. So when a scenario title itself names a package or legacy code, the requirement is removed and added again under a new header with the same rule. When only the body changes, the requirement is MODIFIED in place.

Requirement Purpose sections cannot be changed through deltas. The Purpose lines of `hexagon-layer-constraints` (names `com.gepardec.mega.hexagon`) and `hexagon-boundary-conventions` (mentions isolation from legacy code) are edited directly in the main specs as an implementation task.

### D6: AGENTS.md describes one codebase

The "New Hexagonal Backend" section is rewritten. It no longer describes an active goal of building a new backend beside legacy code; it describes the code under `com.gepardec.mega`, organised in topics. The instruction to use the `clean-ddd-hexagonal` skill now applies to all application code. The structure bullets and architecture rules stay; only their package wording changes.

## Risks / Trade-offs

- [A plain-text reference to the old package is missed] → After the move, `grep -rn hexagon` over `src/main/java`, `src/test/java`, `src/main/resources` (excluding `db/`) and `pom.xml` must return nothing except the class name `HexagonalArchitectureTest`. D4 covers the one reference that tests did not exercise.
- [The text replacement hits something it shouldn't] → The replacement only matches `com.gepardec.mega.hexagon.` (with the trailing dot) and `com.gepardec.mega.hexagon"` for the `importPackages` and package-constant strings. Words like `Hexagonal` and the Liquibase paths are not matched.
- [Stale build output keeps the old generated packages around] → Run `mvn clean` before the first build so `target/generated-sources` no longer holds the `hexagon.generated` classes.
- [Open IDE or local branches see a huge diff] → Accepted. The user confirmed the other open branches are not a concern.

## Migration Plan

Nothing changes in the database, REST contract or deployment configuration. Deploying the new build is enough. To roll back, revert the commits.
