# Proposal

## Why

The `*-rest-api` specs describe the API surface a second time: response fields, nullability and request shapes that the OpenAPI contract in `src/main/resources/openapi` already defines and that the code is generated from. The two copies drift, reviewers check them twice, and the specs become hard to read. The change `migrate-worker-endpoints` already wrote its new endpoints the thin way (design D10 there); the rest of the specs, the project rules and a shared home for the REST conventions are still missing.

## What Changes

- **OpenAPI is the single source of truth for the API surface**: paths, parameters, request and response shapes, field names, nullability and enumerations. Specs describe behaviour: which endpoint exposes which capability, who may call it, how the actor is resolved, and what each error status means.
- **New cross-cutting `rest-api-conventions` spec** that states once what every BC REST spec repeats today:
  - the OpenAPI contract is canonical and REST adapters implement the interfaces generated from it;
  - actor-scoped endpoints resolve the actor from authentication and accept no actor identifier;
  - unauthenticated requests get `401`, callers without the required role `403`;
  - malformed path or query input, including a malformed payroll month or a missing required parameter, gets `400`;
  - a request for an employee that the capability treats as unknown in the requested month gets `404`;
  - a value a capability reports as unknown is returned as `null`, and the field stays present.
- **The four per-BC "contract is defined spec-first" requirements are removed** (monthend, worktime, expense; user and project never had one). The convention replaces them.
- **Existing REST specs are thinned**: response field lists are replaced by the behaviour they stood for, and implementation terms (generated `Dto` types, Java type names, ports and aggregate methods named in `monthend-rest-api`) are removed. Roles, status codes and behavioural rules stay.
- **`worktime-absences` loses its internal class names** (use case, port, adapter, exception and package names). The behaviour stays the same.
- **Project rules in `openspec/config.yaml`**:
  - `context` names the OpenAPI contract as the source of truth for the API surface;
  - `rules.specs`: no response field lists and no internal class names; REST specs state endpoint, exposed capability, role and error semantics;
  - `rules.design`: a change that alters the API carries a high-level contract sketch (paths, fields, types, nullability, error statuses), not 1:1 YAML;
  - `rules.tasks`: the first task of each endpoint group writes the OpenAPI from that sketch.
- **Out of scope**: internal class names in the other domain specs (for example `monthend-zep-mail-processing`, `notification-reminder-scheduling`). They are cleaned when a change touches them anyway; the new spec rule stops new ones. The `hexagon-*` architecture specs keep their class and suffix names, because naming conventions are their subject.

No endpoint, response or status code changes. No behaviour changes.

## Capabilities

### New Capabilities
- `rest-api-conventions`: cross-cutting REST rules: OpenAPI as the canonical contract, actor resolution from authentication, the meaning of `400`, `401`, `403` and `404`, and unknown values as `null`.

### Modified Capabilities
- `monthend-rest-api`: spec-first requirement removed; clarification enrichment, generation result, payroll month format, overview entries and bulk completion responses described without field lists and implementation terms.
- `worktime-rest-api`: spec-first requirement removed; warnings endpoint described without its field list.
- `expense-rest-api`: spec-first requirement removed.
- `user-rest-api`: active-employee list, own profile and hourly-rate upload errors described without field lists.
- `project-rest-api`: project settings entries described without a field list.
- `worktime-absences`: absence query and absence type mapping described without internal class and package names.

## Impact

- **Specs**: one new spec, six modified. No requirement changes meaning; the removed field lists already live in the OpenAPI contract.
- **OpenAPI**: may gain descriptions where a removed spec sentence carried meaning the contract does not yet state (for example, what `null` means for a field). No shape changes.
- **Config**: `openspec/config.yaml` gains `context` and new `rules.specs`, `rules.design` and `rules.tasks` entries.
- **Code**: none expected. Existing REST tests stay the regression check.
- **Future changes**: new REST specs follow the thin style, and API-changing designs carry a contract sketch.
