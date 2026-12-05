# Proposal

## Why

Every ZEP and Personio call still passes through legacy code outside the hexagon. Each ZEP call goes from the adapter to a legacy `*Service` and then to the REST client, and the eight services repeat the same paging loop. The hourly-rate update goes through three layers of SOAP facade. The adapters in `shared/adapter/outbound` are the place for integration code, so the legacy `com.gepardec.mega.zep` and `com.gepardec.mega.personio` packages should end there.

## What Changes

- Move the ZEP REST clients, DTOs and auth headers, the ZEP SOAP provider, and the Personio clients, auth, token handling and DTOs into `shared/adapter/outbound/{zep,personio}`.
- Fold the eight legacy ZEP `*Service` classes into the adapters that call them. One shared paging helper replaces the eight copies of the paging loop.
- Collapse `ZepService`, `ZepServiceImpl`, `@Soap` and `ZepSoapServiceImpl` into one SOAP client for the hourly-rate update.
- Delete `ZepServiceException` and `ZepExceptionMapper`. The generic exception mapper already logs unhandled exceptions and returns 500.
- **Drop the external-system health checks**: the ZEP and Personio wellness checks, their liveness clients and REST client URLs, the always-UP liveness check, the shared health helpers, the two Caffeine caches and the `quarkus-cache` dependency. `/health/well` keeps answering `UP`, with no checks. The frontend polls it but does not display the result. A new health concept will follow in a separate change.
- Replace the legacy injected `Logger` with `io.quarkus.logging.Log` in the moved code.
- `HexagonalArchitectureTest` guards the moved integration packages, the generated ZEP SOAP types and the Google clients instead of the legacy package names.
- Out of scope: `ZepConfig` and `PersonioConfig` stay in `application/configuration`, because the inbound ZEP deep links and `/config` use them too. `/config` and `/info` stay in `rest/`.

## Capabilities

### New Capabilities

_None._

### Modified Capabilities

_None._ This is a refactoring. `zep-rest-integration` (maximum page size, no client-side rate limit, unknown fields ignored) stays true and is kept by the moved clients and DTOs. The wellness checks being dropped were never specified. Their removal is listed under What Changes, and the follow-up health change will specify the new behaviour. The change sets `skip_specs`.

## Impact

- **Code:**
  - Removes the `com.gepardec.mega.zep` and `com.gepardec.mega.personio` packages (56 files), `application/health` (5 files) and `ZepExceptionMapper`.
  - The adapters in `shared/adapter/outbound/{zep,personio}` gain `client`, `dto`, `soap` and `auth` subpackages.
- **Tests:** the legacy service tests (`@QuarkusTest` with mocked REST clients) become plain Mockito adapter tests plus a paging-helper test. The DTO and auth-header tests move with their classes. `ZepExceptionMapperTest` is deleted.
- **Configuration:** removes `quarkus.rest-client.zep-health`, `quarkus.rest-client.personio-health` and `quarkus.cache.caffeine.*` from `application.yaml`.
- **Build:** removes the `quarkus-cache` dependency.
- **Docs:** drops the AGENTS.md "Caching" section and updates the third-party integration notes.
- **Observable:** `/health/well` and `/health` no longer list `ZEP` and `Personio` checks. No API contract, data or ZEP/Personio request changes.
