# Proposal

## Why

The contract declares months as pattern-constrained strings (`MonthValue`), so every generated API and DTO carries `String`. Each resource then parses the month again: in two transport helpers, in a private method in `ExpenseResource`, and in mapper methods for the reverse direction. Each path reports a bad month with a different error type and mapper. `YearMonthParamConverter` already exists in legacy `rest/` but is never registered for a generated parameter. Typing months as `YearMonth` in the contract removes the hand-written parsing. Branch `feature/826` already worked this out, and this change takes over that part of it.

## What Changes

- Replace the `MonthValue` schema (14 references in paths, parameters and schemas) with `type: string, format: year-month`, and map that format to `java.time.YearMonth` in the OpenAPI generator. Generated APIs and DTOs then carry `YearMonth`.
- Show `YearMonth` as a `year-month` string in the served OpenAPI document instead of as a bean.
- Move `YearMonthParamConverter` and its provider into `hexagon/shared/adapter/inbound/rest`. A malformed month in a path or query parameter is answered with `400`.
- Resources take and return `YearMonth` directly, and identifiers are wrapped inline. Delete `MonthEndRestTransportHelper`, `WorkTimeRestTransportHelper`, `ExpenseResource.parsePayrollMonth` and the `YearMonth` → `String` methods of the REST mappers.
- Delete the request-validation exceptions that no code throws any more: `MonthEndRequestValidationException`, `MonthEndRestAdapterException`, `WorkTimeRequestValidationException`, `WorkTimeRestAdapterException` and their two exception mappers.
- A malformed month is still answered with `400 Bad Request`. Its body becomes the framework default and is no longer a list of violations or an `ApiError`. A later error-handling change will define the 400 body.

## Capabilities

### New Capabilities

_None._

### Modified Capabilities

_None._ `rest-api-conventions` already requires `400` for a malformed payroll month. That stays true, and no spec says what the 400 body contains. The change sets `skip_specs`.

## Impact

- **API:** the wire format stays the same: months remain `yyyy-MM` strings in paths, query parameters and bodies. The served OpenAPI document shows `format: year-month` instead of a regex pattern. The body of a 400 for a malformed month changes (see above).
- **Code:** the OpenAPI contract, the generator configuration in `pom.xml`, `application.yaml`, the month-end, work-time and expense REST resources and mappers, and the shared inbound REST package. Removes 8 classes and the legacy `rest/` package, so `com.gepardec.mega.rest` no longer exists.
- **Docs:** AGENTS.md drops its legacy `rest/` row.
