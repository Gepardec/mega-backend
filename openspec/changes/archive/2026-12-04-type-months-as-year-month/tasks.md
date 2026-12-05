# Tasks

Write tests following the `java-junit` skill and the AGENTS.md conventions (plain JUnit for the converter, `@QuarkusTest` with REST-Assured for resources, Instancio setting only the fields under test). Commit after each group, and make sure `mvn test` passes at every commit.

## 1. Converter in the hexagon

- [x] 1.1 Move `YearMonthParamConverter` and `YearMonthParamConverterProvider` to `hexagon/shared/adapter/inbound/rest` (design decision 3). `fromString` returns `null` for null or blank and throws `BadRequestException` for an unparsable value. Move `YearMonthParamConverterTest` and extend it: a valid value, null, blank, `2026-13` and `not-a-month` (`BadRequestException`), and the round trip through `toString`. Verify that the test passes and that `src/main/java/com/gepardec/mega/rest` and `application/rest/provider` no longer exist.

## 2. Contract and generator

- [x] 2.1 Replace all 14 `MonthValue` references with an inline `type: string, format: year-month, example: "2026-09"` and delete `MonthValue` from `shared.yaml` (design decision 1). Add the `typeMappings` and `importMappings` to the `generate-rest-api` execution. Run `mvn generate-sources` and verify the generated sources:
  - `grep -rn "0\[1-9\]|1\[0-2\]" target/generated-sources/openapi` returns nothing, so no month `@Pattern` is left.
  - `grep -rln "YearMonthDto" target/generated-sources/openapi` returns nothing.
  - The month parameters in `MonthEndApi`, `CronApi`, `WorkTimeApi` and `ExpenseApi`, and the month properties of the month-end DTOs and `WorkTimeReportDto`, are `java.time.YearMonth`.
- [x] 2.2 Add the `mp.openapi.schema.java.time.YearMonth` mapping to `application.yaml` as nested keys (design decision 2). Verify with a `@QuarkusTest` that requests `/q/openapi?format=json` and asserts that `YearMonth` is documented as `type: string, format: year-month`.

## 3. Resources and mappers

- [x] 3.1 Switch `MonthEndResource` and `MonthEndCronResource` to the generated `YearMonth` and wrap identifiers inline (design decision 4). Remove `MonthEndRestMapper.map(YearMonth)`. Delete `MonthEndRestTransportHelper` with its test, `MonthEndRequestValidationException`, `MonthEndRestAdapterException` and `MonthEndRestAdapterExceptionMapper`. Verify that `MonthEndResourceTest` passes and covers:
  - a malformed path month answers `400`;
  - a malformed `month` query parameter answers `400`;
  - a request body with `"month": "2026-13"` answers `400`, not `500`;
  - a response month is the string `"yyyy-MM"`.
- [x] 3.2 Switch `WorkTimeResource` and `ExpenseResource` to the generated `YearMonth`. Remove `WorkTimeRestMapper.map(YearMonth)`, `ExpenseResource.parsePayrollMonth`, `WorkTimeRestTransportHelper`, `WorkTimeRequestValidationException`, `WorkTimeRestAdapterException` and `WorkTimeRestAdapterExceptionMapper`. Verify that `WorkTimeResourceTest` and `ExpenseResourceTest` pass, including their existing malformed-month cases (`400`) and a check that `WorkTimeReport.payrollMonth` is the string `"yyyy-MM"`.
- [x] 3.3 Verify that `grep -rn "YearMonth.parse\|TransportHelper\|RestAdapterException" src/main/java/com/gepardec/mega/hexagon` only finds the converter, and that `mvn test` passes.

## 4. Docs

- [x] 4.1 Remove the `rest/` row from the legacy package table in AGENTS.md. Verify that AGENTS.md no longer mentions `YearMonthParamConverter` or a legacy `rest/` package.

## 5. Code hygiene

- [x] 5.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes.
