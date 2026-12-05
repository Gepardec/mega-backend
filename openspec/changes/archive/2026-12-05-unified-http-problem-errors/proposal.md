# Proposal

## Why

Error responses are inconsistent, and clients can't reliably tell errors apart. Hexagon endpoints answer with `{ "message": "..." }` holding an English developer string. The leftover legacy mappers answer `500` with an empty body and validation errors with a list of a different shape. A malformed month gets the framework's default body. The internal-rate CSV upload uses a third shape (`errorCode` + `lines`). Without a machine-readable identifier the frontend can only switch on HTTP status. The hexagon also maps its errors with four near-identical per-topic exception mappers that pick the status through `instanceof` chains, and it answers most business-rule rejections with a blanket `400`.

This work was done once on `feature/826` (archived there as `unified-http-problem-errors`). That branch is based on a state before most of `feature/840`'s refactorings, so it can't be merged or rebased in a reasonable way. This change carries its decisions over to the current code. Parts of it are already done on 840: months are typed as year-month, adapter transport helpers and adapter exception hierarchies are gone, the custom `ObjectMapper` resolver is deleted, and all endpoints live in the hexagon.

## What Changes

- **BREAKING**: Every error response becomes an RFC 9457 problem detail with media type `application/problem+json`. The body carries `title`, `status`, `instance` and an optional `detail`. Problems raised for a topic-specific reason also carry a stable `code` extension member that clients switch on. `type` is not used.
- **BREAKING**: The `ApiError` schema (`{ message }`) is removed from the OpenAPI contract and replaced by a `Problem` schema.
- **BREAKING**: Missing mandatory fields and constraint violations give one shape: a `400` problem with a `violations` array of `{ field, in, message }`. Path or query values that can't be parsed into their type get the framework's default 4xx problem without `violations`.
- **BREAKING**: Internal-rate CSV upload failures become problems. The codes move to `code` (for example `INTERNAL_RATES_BAD_FORMAT`), `lines` stays as an extension member, and `errorCode` is removed.
- **BREAKING**: The ZEP mail webhook no longer echoes the raw exception message in its `500` response.
- **BREAKING**: Business-rule rejections get the status of their kind instead of a blanket `400`: `409` when the state of the addressed object forbids the operation (a done clarification, Leistungsnachweis on a non-billable project), `422` when a well-formed request refers to something that doesn't fit (an inactive project or employee context, an employee outside the project, a project without an active lead, a task type that can't be bulk-completed, unknown employees in the CSV).
- **BREAKING**: An authenticated employee who isn't active in the requested month gets `422` instead of `404`, on the work-time report and warnings, the worktime summaries and the expense receipt summary. No URL addresses that employee. This replaces the `404` rule in `rest-api-conventions`.
- **BREAKING**: Failures the caller can't fix stop being `400`. Stored month-end data that breaks a structural rule and a user without a ZEP username give `500` without `code` or `detail`. Duplicate users for the authenticated email give `500` instead of `403`.
- **BREAKING**: When ZEP or Personio answers a call with an HTTP error status, the API answers `502` without `code` or `detail`, instead of passing on the downstream status. Today a ZEP `401` or `404` looks like our own `401` or `404`.
- Problems produced by the framework (authentication, input validation, unknown routes, malformed JSON, unexpected errors) carry no `code`. `5xx` responses never expose exception messages.
- The Quarkiverse `quarkus-http-problem` extension renders and logs all problems. The Quarkus platform BOM manages its version.
- Hexagon errors are classified in one place: one shared, HTTP-free catalogue of error codes, each with a category, one domain exception that carries a code, and one inbound mapper that turns the category into a status. Codes name the reason without a topic prefix, and a reason raised by several topics has one code: an employee not active in the month is `EMPLOYEE_NOT_ACTIVE` in worktime, expense and month-end alike. Every `403` has the code `FORBIDDEN`. The per-topic exception classes, the four per-topic domain mappers and the hexagon forbidden mapper are removed.
- The remaining legacy code goes: the `application/exception/mapper` package, `ValidationViolation`, and `LoggerProducer`, which only those mappers use. Nothing is left outside `com.gepardec.mega.hexagon`.
- Unknown request-body fields stay ignored. 826 rejected them with `400`; 840 chose the Quarkus default, and this change keeps it.

## Capabilities

### New Capabilities

None. The error contract goes into `rest-api-conventions`, which already owns the meaning of the common error statuses.

### Modified Capabilities
- `rest-api-conventions`: Adds the problem-detail format, the `code` member (one code per reason across the API), status by kind of rejection, the validation-error shape, non-disclosure in `5xx` responses, server errors for faults the caller can't fix, and `502` for failing external systems. Authentication and role rejections and malformed input are restated as problems. The "unknown employee for the requested month" rule moves from `404` to `422`.
- `worktime-rest-api`: The summary endpoints answer `422` instead of `404` for an employee not active in the month, and the report and warnings endpoints document the same `422`.
- `expense-rest-api`: The receipt summary answers `422` instead of `404` for an employee not active in the month.
- `monthend-rest-api`: Project-lead bulk completion rejects an unsupported task type with `422` instead of `400`.
- `project-rest-api`: Enabling Leistungsnachweis on a non-billable project is rejected with `409` instead of `400`.
- `user-rest-api`: CSV upload failures become problems with `code` and `lines`; unknown employees give `422` instead of `400`.
- `monthend-zep-mail-processing`: The webhook's `500` response no longer contains the exception message.
- `hexagon-boundary-conventions`: Adds how hexagon failures are expressed: a code from one shared catalogue and a transport-neutral category, translated into HTTP only by the inbound adapter.
- `hexagon-layer-constraints`: Adds an architecture rule that domain and application packages don't depend on JAX-RS or the problem-details library.

## Impact

- **API contract**: `openapi/schemas/shared.yaml` (`ApiError` becomes `Problem` plus `Violation`), `openapi/responses/common.yaml` (error responses switch to `application/problem+json`, new `Conflict`, `UnprocessableContent` and `BadGateway` responses), every path file that references them, and the CSV upload's error schema in `openapi/schemas/user.yaml` and `openapi/paths/user.yaml`. The frontend's generated client changes for every error type.
- **Frontend**: Has to read `code`, not `message` or `errorCode`, and handle `application/problem+json`. Must ship together with this change.
- **Dependencies**: `io.quarkiverse.httpproblem:quarkus-http-problem`, version from the Quarkus platform BOM.
- **Generator config**: `generateJsonCreator=false` for `jaxrs-spec`, so missing body fields reach bean validation.
- **Hexagon code**: the error types in `monthend`, `worktime`, `project`, `user` and `expense` and the shared `ForbiddenException` are replaced by one `DomainException` (only `UnknownUsersException` stays as a subclass); the per-topic domain mappers, `UserResource`, `ZepMailWebhookResource`, `UserRepositoryAdapter`, the month-end aggregates' structural checks, the clarification request DTOs (`@NotBlank`), resource parameter names, and `HexagonalArchitectureTest`.
- **Legacy code**: `com.gepardec.mega.application` is deleted with its tests; `AGENTS.md` drops its legacy architecture section.
- **Logging**: The extension logs `4xx` at INFO and `5xx` at ERROR. The forbidden mapper's WARN line, which logged the user's email, goes away.
- **Source**: Most of the code can be taken from `feature/826` and adapted; see design.md.
