# Design

## Context

See proposal.md for the motivation. Current state relevant to the approach:

- **OpenAPI contract:** `src/main/resources/openapi/openapi.yaml` plus files under `paths/`, `schemas/`, `parameters/` and `responses/`. The build bundles it and generates JAX-RS interfaces and models (`jaxrs-spec`). Schemas already declare `required`, `nullable` and enumerations, for example `WorkTimeWarning` (`date` and `hours` required and nullable) and the closed `Role` enum in `schemas/shared.yaml`.
- **Roles are not in the contract.** Paths declare only `bearerAuth`. Which role an endpoint needs is enforced in the REST adapters, so specs are the only documented place for it.
- **Null handling:** there is no Jackson serialization-inclusion override, so `null` fields are written, not omitted. The "unknown is `null` and the field stays present" convention matches current behaviour.
- **Spec style today:**
  - `monthend-rest-api`, `worktime-rest-api` and `expense-rest-api` each carry their own "contract is defined spec-first" requirement.
  - `user-rest-api`, `project-rest-api` and parts of `monthend-rest-api` list response fields.
  - `monthend-rest-api` names a port method, an aggregate and generated `Dto` types.
  - `worktime-absences` names its use case, port, adapter, exception and package.
  - `monthend-rest-api` still has a `TBD` Purpose from an old archive.
- **Precedent:** the archived change `migrate-worker-endpoints` already wrote its endpoints thin and put a contract sketch in its design (D10 there).

## Goals / Non-Goals

**Goals:**
- Each fact about the API surface lives in exactly one place: shapes in OpenAPI, behaviour in specs.
- Future changes follow the same split without anyone having to remember it, because the project rules say so.

**Non-Goals:**
- Removing class names from the domain specs outside the REST layer and `worktime-absences`.
- Removing per-BC error scenarios that the new convention now also covers.
- Putting roles into the OpenAPI contract (for example an `x-roles` extension). Nothing reads such an extension, so it would be a second unenforced copy.
- Any change to endpoints, responses or status codes.

## Decisions

### D1: One cross-cutting `rest-api-conventions` spec

- It holds the rules every BC repeats: the canonical contract, actor from authentication, `401`/`403`, `400` for malformed input, `404` for an employee unknown in the month, unknown as `null`.
- The name has no BC prefix, as the project rules allow for cross-cutting specs.
- **The `404` rule is conditional.** It applies only where a capability rejects an employee as not active in the month. Monthend answers `403` for an unknown project in bulk completion, which is a different rule and stays in `monthend-rest-api`.
- **Tags are not part of the convention.** Tag granularity is a contract design choice visible in OpenAPI itself.
- **Alternative: add the rules to `hexagon-boundary-conventions`.** That spec is about internal boundaries (actor context, shared kernel, identifiers) and is read by people working inside the hexagon. The REST conventions describe what a client observes, so they get their own spec.

### D2: What stays in a REST spec and what goes

```
stays in the spec                          goes to OpenAPI only
-----------------------------------------  -----------------------------------
endpoint -> capability it exposes          response field lists
required role                              field types, formats, nesting
actor resolution, if it differs from       request body shapes
  the convention
behavioural rules (who may create what,    enumerations of response values,
  what counts as "newly completed")          unless the closed set is itself
error statuses and when they happen          a behavioural promise
a single field name when a behaviour
  depends on it (`subjectEmployeeId`,
  `failedUserIds`, `enabled`)
```

- Removed field lists are replaced by the behaviour they stood for. For example, "`canEditText` is `true` only when ..." becomes "the edit-text flag is `true` only when ...".
- **The closed role set in `user-rest-api` stays.** "No other role identifier appears" is a promise to clients, not just a shape.
- **CSV formats stay** in `user-rest-api` (internal-rates upload and template). They are file contents that OpenAPI describes only as a string.
- **Existing per-BC error scenarios stay** even though the convention covers them. Removing them would be churn without a reader benefit. New specs may rely on the convention instead.

### D3: Project rules in `openspec/config.yaml`

Proposed text, worded as constraints and kept short because the CLI injects it into every matching artifact:

```yaml
context: |
  REST API surface: the OpenAPI contract in src/main/resources/openapi is the
  single source of truth for paths, parameters, request/response shapes, field
  names, nullability and enumerations. Cross-cutting REST rules live in the
  rest-api-conventions spec.

rules:
  specs:
    # existing naming rule unchanged
    - (scenario rule, with "JSON field names are fine" replaced by:)
      Endpoints, status codes and domain concepts are fine. Name a single JSON
      field only when a behaviour depends on it; never list response fields.
    - Do not name internal classes, ports, use cases, exceptions, packages or
      Java types, neither in requirement text nor in scenario titles.
    - REST specs state per endpoint which capability it exposes, the required
      role, and error semantics beyond rest-api-conventions. Do not repeat the
      conventions.
  design:
    - When a change adds or changes REST endpoints, add a decision with a
      high-level API contract sketch: method, path, tag, role, response fields
      with type and nullability, error statuses with their cause, removed paths.
      Not 1:1 OpenAPI YAML.
  tasks:
    # existing rules unchanged
    - For each group that adds or changes an endpoint, the first task writes
      the OpenAPI paths and schemas from the design's contract sketch, verified
      by generating the API interfaces and comparing with the sketch.
```

- **Facts go in `context`, instructions in `rules`.** `context` is shown for every artifact, and rules only when their artifact is written, so each instruction appears where it applies.
- **Alternative: only `context`.** It is cheaper, but an instruction buried in background text is easier to miss while writing tasks.

### D4: `worktime-absences` is rewritten with REMOVED + ADDED

- A MODIFIED block must keep every existing scenario title, and two titles contain class names ("Unknown employee raises WorkTimeUserNotFoundException", "ZEP absence type is mapped to AbsenceType"). One requirement title names the enum.
- So both requirements are removed and added again under new titles with the same behaviour. Validation and archive accept this. The archived spec reads clean, at the cost of a delta that looks bigger than it is.
- **Alternative: MODIFIED with the old titles.** This was rejected because it would leave the class names in the titles, the part readers see first.

### D5: OpenAPI must carry what the specs stop saying

- Thinning is only safe if every removed sentence is either pure shape (already in the schema) or moved somewhere.
- Where a removed sentence carried meaning that a schema cannot show, the meaning moves into an OpenAPI `description`. Examples:
  - what `null` means for a field (release date not set, subject employee absent);
  - what the capability flags of a clarification mean;
  - that `isExternal` derives from the ZEP username.
- This changes no shape and no generated signature.

### D6: No contract sketch for this change

This change alters no endpoint, so the D3 design rule does not apply to it. That is deliberate and shows the rule's condition.

## Risks / Trade-offs

- **[The convention claims behaviour some endpoint does not have]**, such as an endpoint that omits a `null` field or answers `500` for a malformed month. → A task runs the existing REST tests and spot-checks each convention against one endpoint per BC. Any deviation is reported, not silently fixed here.
- **[Meaning is lost when field lists are removed]** → D5 and its task check each removed sentence against the contract.
- **[Rules in `config.yaml` grow long and get ignored]** → Short, imperative entries; the reasoning lives in this design, not in the config.
- **[Older archived changes still show the old style]** → Accepted. Archives are history; only main specs and new changes follow the new rules.

## Migration Plan

No deployment impact. The config and OpenAPI description updates land with the spec deltas in one commit. Rollback means reverting that commit.
