# Proposal

## Why

The 17 ZEP and Personio response DTOs are already records, but each one also has a nested `Builder` that only Jackson uses. Jackson fills the builder's annotated fields and passes it to a `@JsonCreator` constructor, which copies every field into the canonical constructor. No code calls these builders. Each DTO repeats its field list three times (components, builder fields, copy constructor), so adding or renaming a field means three edits. Jackson 2.22 (Quarkus 3.40) reads records directly, and `ZepEmployeeReleaseDateUpdate` and `ZepResponse` already work that way.

## What Changes

- Remove the nested `Builder` and the `@JsonCreator` builder constructor from the 17 DTOs:
  - ZEP (`shared/adapter/outbound/zep/dto`): `ZepAbsence`, `ZepAttendance`, `ZepAttendanceDirectionOfTravel`, `ZepBillingType`, `ZepEmployee`, `ZepEmploymentPeriod`, `ZepLanguage`, `ZepMeal`, `ZepProject`, `ZepProjectEmployee`, `ZepProjectEmployeeType`, `ZepProjectTask`, `ZepReceipt`, `ZepReceiptAttachment`, `ZepRegularWorkingTimes`, `ZepSalutation`
  - Personio (`shared/adapter/outbound/personio/dto`): `PersonioEmployeeDto`
- Move the JSON names (`@JsonProperty`) and formats (`@JsonFormat`) from the builder fields onto the record components. Move `@JsonIgnoreProperties(ignoreUnknown = true)` onto the record.
- Add deserialization tests for the top-level DTOs that have none yet, so the JSON names are checked against real response shapes.
- Out of scope: `ValidationViolation` (legacy, removed by feature/826) and the test-data helper `WarningTestBookingBuilder`.

## Capabilities

### New Capabilities

_None._

### Modified Capabilities

_None._ This is a refactoring. ZEP and Personio responses are read exactly as before. The `zep-rest-integration` requirement that unknown response fields are ignored stays true, because every record keeps `ignoreUnknown`. The change sets `skip_specs`.

## Impact

- **Code:** the 17 DTO files only. Field names, types and canonical constructors stay the same, so adapters, MapStruct mappers and tests that build DTOs keep compiling unchanged.
- **Tests:** new deserialization tests next to the DTOs. Existing DTO tests (`ZepAttendanceTest`, `ZepMealTest`, `ZepProjectTest`, `ZepProjectTaskTest`, `ZepProjectEmployeeTest`) must pass unchanged.
- **Observable:** none. No API contract, data or ZEP/Personio request changes.
