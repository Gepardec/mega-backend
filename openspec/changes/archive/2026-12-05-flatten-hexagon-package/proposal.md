# Proposal

## Why

Every feature now lives in `com.gepardec.mega.hexagon`, and the legacy code it was kept apart from is gone. The extra `hexagon` package level no longer separates anything, and specs and agent instructions still describe a "new backend next to legacy code" that does not exist anymore.

## What Changes

- Move all main and test code from `com.gepardec.mega.hexagon.*` to `com.gepardec.mega.*`, including the generated OpenAPI interfaces and models (`com.gepardec.mega.generated.*`).
- Update every place that names the package as text: the OpenAPI filter class in the application configuration, the generator packages in the build, and the package patterns in the architecture and parameter-name tests.
- Keep the Liquibase changelogs and changeset ids under `db/changelog/hexagon/` unchanged, because Liquibase identifies applied changesets by file path; new changelogs keep going there.
- Rewrite the agent instructions so they describe one codebase instead of a new backend beside legacy code.
- Clean up the specs: drop package locations from requirements and scenarios, describe layering rules in terms of layers instead of package patterns, and remove requirements that existed only to bridge legacy code.
- No REST, database or behaviour change. No **BREAKING** change for API callers.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `hexagon-layer-constraints`: layering rules are stated per layer instead of `..hexagon..` package patterns. Four requirements whose scenario titles named packages or legacy code are restated under new headers; the third-party rule names ZEP SOAP types instead of legacy integration code.
- `hexagon-transaction-boundary`: transaction rules are stated per layer instead of the `hexagon` package.
- `hexagon-boundary-conventions`: the shared-kernel requirement drops package names; the inbound-port requirement is restated without packages (also fixing its self-contradicting last sentence); the legacy-compatibility requirement is removed.
- `project-aggregate`: the framework-independence scenario drops package names.
- `user-aggregate`: shared-kernel residency of `FullName` and `ZepUsername` is stated without package names.
- `employment-periods-aggregate`: drops its package location.
- `regular-working-times-aggregate`: drops its package location.
- `shared-user-project-refs`: `UserRef` and `ProjectRef` are placed in the shared kernel without package paths.
- `monthend-clarifications`: clarification events drop their package path.
- `monthend-zep-mail-processing`: the mailbox port and mail models drop package paths.
- `monthend-absent-employee-auto-completion`: the scheduler drops its package path.
- `notification-clarification-lifecycle`: references to legacy classes and packages are removed.
- `notification-reminder-scheduling`: the requirement to relocate the office calendar utility out of the legacy package is removed.
- `worktime-warnings`: the warning-type vocabulary requirement is restated under a new header, justified by stable frontend translation keys instead of the legacy feature.

## Impact

- All 549 Java files under `src/main/java` and `src/test/java` change package; no logic changes.
- `pom.xml` (OpenAPI generator packages), `src/main/resources/application.yaml` (OpenAPI filter class).
- `HexagonalArchitectureTest` and `ResourceParameterNamesTest` package patterns.
- `AGENTS.md`.
- 14 main specs (via the deltas above) plus the Purpose lines of `hexagon-layer-constraints` and `hexagon-boundary-conventions`.
- Not affected: database schema and Liquibase history, REST contract, deployment configuration (no package references in `mega-backend-ci`), frontend, archived changes.
