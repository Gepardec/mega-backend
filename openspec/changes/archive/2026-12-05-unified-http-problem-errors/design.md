# Design

## Context

See proposal.md for the motivation. This change re-does `feature/826` (archived there as `2026-11-05-unified-http-problem-errors`) on top of `feature/840`. Its decisions stand unless this document says otherwise; its code can be read with `git show feature/826:<path>` and ported file by file.

How errors are produced on 840 today:

```
 hexagon                                                       legacy (com.gepardec.mega.application)
 -------                                                       --------------------------------------
 MonthEndException (8 subclasses) --> MonthEndDomainExceptionMapper   ApplicationExceptionMapper (Exception) -> 500, empty
 WorkTimeException (2)            --> WorkTimeDomainExceptionMapper   WebApplicationExceptionMapper          -> passthrough
 ProjectException (2)             --> ProjectDomainExceptionMapper    ConstraintViolationExceptionMapper     -> [{property,message}]
 ExpenseException (1)             --> ExpenseDomainExceptionMapper    HibernateConstraintViolation...Mapper  -> 400 (dead)
 shared ForbiddenException        --> ForbiddenExceptionMapper        (all use LoggerProducer)
 UnknownUsersException            --> caught in UserResource -> { errorCode, lines }
       all hexagon mappers        --> ApiError{message}
```

What 840 already did that 826 also did:
- Months are `format: year-month` and generated as `YearMonth`; `YearMonthParamConverter` sits in `shared/adapter/inbound/rest` and throws `BadRequestException` (826 task 4.1).
- The transport helpers, the adapter exception hierarchies and their two mappers are gone (826 task 4.2).
- `JacksonObjectMapperContextResolver` is deleted; the Quarkus-managed `ObjectMapper` serves both directions and is lenient (826 task 1.3, minus strictness).
- All endpoints are in the hexagon. There is no legacy resource left, so 826's legacy-endpoint test (`WorkerResourceProblemTest`) has no target. `UnauthorizedException`, `ZepExceptionMapper` and the legacy `ValidationViolation` location are gone already.

What is new on 840 and 826 didn't know:
- The `expense` topic with `ExpenseException`, `ExpenseEmployeeNotFoundException` and `ExpenseDomainExceptionMapper`.
- AGENTS.md states that topics organise the code but form one application, so they share one error catalogue (D2).
- `ActiveEmployeeResolver`, which throws `WorkTimeUserNotFoundException` for the three worktime summaries and the warnings, and `rest-api-conventions`, which made "employee not active in the month" a `404`.
- The topic vocabulary replaced "bounded context" (AGENTS.md); ZEP and Personio REST access is folded into `shared/adapter/outbound`.
- `LoggerProducer` is used only by the legacy mappers.

Constraints carried over from 826: the contract is bundled into `target/generated-sources/openapi-bundle/openapi/openapi.yaml`, which feeds `jaxrs-spec` and the frontend's client; `quarkus.http.auth.proactive` is `false`, so authentication failures pass through JAX-RS mappers; Quarkus is 3.40.1, whose platform BOM manages `quarkus-http-problem`.

## Goals / Non-Goals

**Goals:**
- One rendering path for all problems: the extension. Our code only classifies errors.
- Hexagon code classifies each failure once, at its definition, with no HTTP knowledge.
- The `Problem` schema matches the JSON on the wire, and a test enforces it.
- Nothing remains outside `com.gepardec.mega.hexagon`.

**Non-Goals:**
- Rejecting unknown request-body fields (826 D11's strict resolver). 840 chose the lenient Quarkus default; this change keeps it.
- Re-evaluating `403` rejections and `404`s for URL-addressed objects.
- `type` URIs or a problem-type registry, success envelopes, frontend changes.
- Making outbound adapters translate client exceptions into port-level failures (826 D14 alternative).

## Decisions

826's decisions D1–D17 carry over. Below is each one as it applies now; only the differences are explained in full.

### D1: `quarkus-http-problem` without a version
Unchanged. The dependency has no `<version>`; the platform BOM of Quarkus 3.40.1 manages it.

### D2: One shared error catalogue and one domain exception
Changed from 826. 826 had one code enum and one exception per bounded context, derived the code as `<context>_<constant>`, and rejected a single global enum "because every context would then depend on a shared list of all failures". On 840 the topics form one application and may use each other's types directly (AGENTS.md), so that reason is gone, and the per-topic split only added types:
- `shared/domain/error`: `ErrorCategory` (`NOT_FOUND | FORBIDDEN | CONFLICT | UNPROCESSABLE | INVALID`), the enum `ErrorCode`, whose constants carry their category and whose constant name is the wire code, and the concrete `DomainException(ErrorCode, message[, cause])` exposing `errorCode()`. There is no `ErrorCode` interface, `topic()` or `SharedErrorCode`.
- Code throws `new DomainException(ErrorCode.TASK_NOT_FOUND, …)`. A subclass exists only when the failure carries data or code catches exactly that failure: today only `UnknownUsersException`, which `UserResource` catches to compute `lines`. The per-topic exceptions (`MonthEndException`, `WorkTimeException`, `ProjectException`, `ExpenseException`), their per-failure subclasses and the shared `ForbiddenException` are removed; nothing catches them by type.
- **No topic prefix.** A code names the reason; uniqueness comes from the enum. A prefix split one reason into several codes: "employee not active in the month" was `WORKTIME_USER_NOT_FOUND`, `EXPENSE_EMPLOYEE_NOT_FOUND` and `MONTHEND_EMPLOYEE_CONTEXT_NOT_FOUND`. A reason raised by several topics now shares one constant. Where a name alone would be ambiguous it names its subject (`TASK_NOT_FOUND`, `INTERNAL_RATES_BAD_FORMAT`).
- **Every `403` is `FORBIDDEN`.** 826's `MONTHEND_ACTOR_NOT_AUTHORIZED` merges into it: a client can't act differently on the two, and `detail` keeps the specific reason for developers.
- The CSV upload's empty-file and bad-format codes are detected only by the adapter's parsing, but live in the same enum, so there is one list of every code and no interface just for them.
- `ErrorCodeTest` checks the format (upper snake case) and pins every constant with its category, so a rename or a recategorisation fails the build until it's deliberate.
- *Alternatives:* keep 826's per-topic enums and exceptions (rejected: the isolation they bought no longer exists); keep the prefix by convention (rejected: it adds no information a client uses and invites duplicate codes).
- *Trade-off:* every new failure edits the same enum. Constants are grouped by topic with a comment per group.

**Code catalogue.** All codes differ from 826 except `PROJECT_NOT_FOUND` and `FORBIDDEN`; nothing has shipped with 826's codes.

| `ErrorCode` constant | Category | Status | Raised by | Replaces (826) |
|---|---|---|---|---|
| `TASK_NOT_FOUND` | NOT_FOUND | 404 | monthend | `MONTHEND_TASK_NOT_FOUND` |
| `CLARIFICATION_NOT_FOUND` | NOT_FOUND | 404 | monthend | `MONTHEND_CLARIFICATION_NOT_FOUND` |
| `PROJECT_NOT_FOUND` | NOT_FOUND | 404 | project | — |
| `FORBIDDEN` | FORBIDDEN | 403 | shared role/actor check, monthend eligibility | `FORBIDDEN`, `MONTHEND_ACTOR_NOT_AUTHORIZED` |
| `CLARIFICATION_CLOSED` | CONFLICT | 409 | monthend | `MONTHEND_CLARIFICATION_CLOSED` |
| `LEISTUNGSNACHWEIS_NOT_APPLICABLE` | CONFLICT | 409 | project | `PROJECT_LEISTUNGSNACHWEIS_NOT_APPLICABLE` |
| `EMPLOYEE_NOT_ACTIVE` | UNPROCESSABLE | 422 | worktime (`ActiveEmployeeResolver`, report), expense, monthend employee context | `WORKTIME_USER_NOT_FOUND`, `MONTHEND_EMPLOYEE_CONTEXT_NOT_FOUND`; new for expense |
| `PROJECT_NOT_ACTIVE` | UNPROCESSABLE | 422 | monthend project context | `MONTHEND_PROJECT_CONTEXT_NOT_FOUND` |
| `EMPLOYEE_NOT_ASSIGNED_TO_PROJECT` | UNPROCESSABLE | 422 | monthend | `MONTHEND_EMPLOYEE_NOT_ASSIGNED_TO_PROJECT` |
| `NO_ELIGIBLE_PROJECT_LEAD` | UNPROCESSABLE | 422 | monthend | `MONTHEND_NO_ELIGIBLE_PROJECT_LEAD` |
| `TASK_TYPE_NOT_BULK_COMPLETABLE` | UNPROCESSABLE | 422 | monthend | `MONTHEND_TASK_TYPE_NOT_BULK_COMPLETABLE` |
| `INTERNAL_RATES_UNKNOWN_USERS` | UNPROCESSABLE | 422 | user (`UnknownUsersException`) | `USER_INTERNAL_RATES_UNKNOWN_USERS` |
| `INTERNAL_RATES_EMPTY_FILE` | INVALID | 400 | user CSV adapter | `USER_INTERNAL_RATES_EMPTY_FILE` |
| `INTERNAL_RATES_BAD_FORMAT` | INVALID | 400 | user CSV adapter | `USER_INTERNAL_RATES_BAD_FORMAT` |

There is no `VALIDATION_FAILED` code (D16).

### D3: One `DomainProblemMapper`
Unchanged apart from D2's types. `shared/adapter/inbound/rest/DomainProblemMapper extends ExceptionMapperBase<DomainException>` holds the only category-to-status mapping (`404/403/409/422/400`) and exposes `problemOf(ErrorCode)`, which `UserResource` reuses for its CSV problems, reading the codes from `ErrorCode`. It replaces `MonthEndDomainExceptionMapper`, `WorkTimeDomainExceptionMapper`, `ProjectDomainExceptionMapper`, `ExpenseDomainExceptionMapper` and `ForbiddenExceptionMapper`.

### D4: `code` only on problems we raise
Unchanged. Framework problems carry no `code`; the frontend's rule is `code ?? status`, plus `violations` for field errors.

### D5: Adapters don't parse input by hand
Done on 840. What's left from 826: `UserResource` throws `HttpProblem` built from `problemOf` with `.with("lines", …)` and rethrows `IOException` unchecked; `ZepMailWebhookResource` drops its `catch (Exception)`, so the catch-all answers the `500` and logs it at ERROR.

### D6: Non-authorization faults are plain unchecked exceptions
Unchanged. `UserRepositoryAdapter.findByEmail` throws `IllegalStateException` without the email when several users share it. `SetLeistungsnachweisEnabledService` already has no lead check on 840.

### D7: The contract owns `Problem`
Unchanged. `ApiError` becomes `Problem` (`title`, `status` required; `instance`, `detail`, `code`, `violations`, `field` optional; `additionalProperties` unset so `lines` is allowed and the generator doesn't emit a `HashMap` subclass) plus `Violation` (`field`, `in` enum `path|query|header|form|body|?`, `message`). `InternalRateUploadError` becomes `InternalRateUploadProblem` = `allOf[Problem, {lines}]`. All of `responses/common.yaml` switches to `application/problem+json`. New on 840: the `expense.yaml` and `application.yaml` paths reference the common responses too and pick up the change automatically.

New responses in `responses/common.yaml`: `Conflict` (409), `UnprocessableContent` (422) and `BadGateway` (502). Which operations reference which:

| Operation | Added responses |
|---|---|
| month-end clarification edit, resolve, delete | 409 |
| month-end clarification create, premature preparation | 422 |
| project-lead bulk completion | 422 |
| `PUT /projects/{projectId}/leistungsnachweis-enabled` | 409 |
| `POST /users/internal-rates` | 422 (`InternalRateUploadProblem`) |
| `GET /worktime/{payrollMonth}`, warnings, the three worktime summaries | 422; existing 404 removed from the summaries |
| `GET /expenses/receipt-summary/{payrollMonth}` | 422; existing 404 removed |
| every operation that reads from ZEP or Personio | 502 |

The task step that writes these checks each operation's current responses; the table names the intent, the contract is the source of truth.

### D8: Remove all legacy code
Extended. Besides the four remaining mappers, their tests and `ValidationViolation` (now in the mapper package), `LoggerProducer`, `LoggerProducerTest` and `LoggerProducerMock` go: nothing outside the mappers injects a `Logger`. The `com.gepardec.mega.application` package disappears, and AGENTS.md drops the "Architecture (Legacy)" table and the remark that 826 removes it.

### D9: Logging
Unchanged. The extension logs `4xx` at INFO and `5xx` at ERROR under `http-problem`; `quarkus.http-problem.include-details` stays `false`.

### D11: `ObjectMapper` — lenient, as on 840
826 needed to delete the custom resolver because it skipped the extension's `ObjectMapperCustomizer`; 840 already deleted it. 826 then added `StrictServerObjectMapperResolver` to keep rejecting unknown request fields. That is dropped: 840 decided on the lenient default, and an unknown field is not an error a client can act on. A test checks that a problem body has no `stackTrace` or `cause`, which proves the extension's serializer is in use.

### D12, D15: Resource parameter names match the generated interfaces
Unchanged. The extension resolves `in: "body"` only when the resource method's body parameter has the generated interface's name. A unit test reflects over every class implementing a `..hexagon.generated.api..` interface and compares parameter names (the build uses `-parameters`). 840's resources are renamed where they differ, including `ExpenseResource` and `ApplicationResource` if needed.

### D13: `generateJsonCreator=false`
Unchanged. With the default creators, a missing required field fails in Jackson before bean validation and yields `field: "?"` instead of `violations`. Generated DTOs on 840 are still fluent-setter classes (840's record change only touched outbound ZEP/Personio DTOs), so code that calls required-args DTO constructors switches to the fluent setters.

### D14: Failed outbound REST-client calls become `502`
Unchanged. `OutboundHttpFailureProblemMapper extends ExceptionMapperBase<ClientWebApplicationException>` answers `502` without `detail` or `code`. On 840 the REST clients live in `shared/adapter/outbound/{zep,personio}`; adapters that handle failures locally keep doing so (`ZepProjectTaskAdapter` treats `404` as empty, `PersonioEmployeeAdapter` swallows every failure). The async ZEP attendance path awaits a `Uni`, which rethrows the original exception, so it reaches the mapper too; the contract test covers the synchronous report path.

### D16: Structural invariants are defects
Unchanged. The compact constructors of `MonthEndTask` and `MonthEndClarification` and the `unsupported task type` default branch throw `IllegalArgumentException`; the missing-ZEP-username checks in `ActiveEmployeeResolver`, `GetWorkTimeReportService` and `GetReceiptSummaryService` throw `IllegalStateException`, so `EMPLOYEE_NOT_ACTIVE` means only "not active in the month". The rules a request can break get their own codes: `TASK_TYPE_NOT_BULK_COMPLETABLE` (thrown by `CompleteProjectLeadMonthEndTasksService`) and `NO_ELIGIBLE_PROJECT_LEAD` (thrown by the clarification factory before construction). Blank clarification text gets `@NotBlank` in the contract for `CreateClarificationRequest` and `UpdateClarificationTextRequest`; `PrematureMonthEndPreparationService`'s blank check becomes an `IllegalArgumentException` guard behind bean validation.

### D17: Status by kind of rejection — applied to the employee-not-active case too
Unchanged rule. On 840 it also covers `ActiveEmployeeResolver` and the expense summary: the authenticated employee is not addressed by any URL, so not being active in the month is `422`, not `404`. This replaces the `404` requirement in `rest-api-conventions` (decided with the user when planning this change).

### D18: Drop `quarkus-undertow`
New on 840, found while implementing. With `quarkus-undertow` on the classpath, the servlet container answered requests that no JAX-RS resource matched with its own `404`, so an unknown route never reached the extension and got no problem body. Nothing in the code uses servlets, filters or `jakarta.servlet`, so the dependency is removed and unmatched routes fall through to RESTEasy Reactive, which the extension renders as a problem without `code`. `ProblemContractTest` covers the unknown route.
- *Alternative:* keep undertow and register a servlet error page that writes a problem (rejected: a second rendering path besides the extension, against the goal of one).

### D10: Tests
As in 826, adapted:
- A problem contract test in `shared/adapter/inbound/rest` deserializing into the generated `ProblemDto`: domain `404`, malformed month `400`, bean-validation `400`, `401` without code, `403` with `FORBIDDEN`, `500` without detail or code, `502` for a failing ZEP call, success still `application/json`.
- `DomainProblemMapperTest`, `OutboundHttpFailureProblemMapperTest`, `ErrorCodeTest` (format and pinned constants with categories), the parameter-name test.
- REST tests switch from `ApiErrorDto`/`errorCode` to JSON-path assertions on `status` and `code` (so they don't depend on the contract swap's order) (`MonthEndResourceTest`, `WorkTimeResourceTest`, `UserResourceTest`) and gain the new status cases, including the expense and worktime summary `422`s.
- `HexagonalArchitectureTest` gains the JAX-RS / problem-library rule for domain and application.

## Risks / Trade-offs

- [`ExceptionMapperBase` is internal API of the extension] → The contract test covers domain problems end to end; if an upgrade breaks it, fall back to a `ProblemPostProcessor`.
- [Frontend breaks on every error path at once, and three summaries move from `404` to `422`] → Breaking change, released together with the frontend; no transition mode.
- [Porting 826 code that predates 840's refactorings] → Port per file and re-read the 840 version first; never check out 826 files wholesale. Classes renamed or moved on 840 (services using `ActiveEmployeeResolver`, ZEP adapters in `shared`) are edited in place.
- [Domain messages go into `detail`] → Current messages hold IDs, not personal data; new messages must not include personal data.
- [Reclassifying invariant failures as `500` raises the 5xx rate] → Intended; they were hidden behind `400`s nobody alerted on.
- [Operations without a JSON success body produce only `application/problem+json`, so a strict `Accept: application/json` gets `406`] → Accepted in 826; generated clients send the matching `Accept`.

## Migration Plan

1. Merge this change on `feature/840`; `feature/826` is then obsolete and can be deleted after the user confirms.
2. Release together with the frontend version that reads `code` and `application/problem+json`.

Rollback: revert the change as a whole. No data or schema migrations.
