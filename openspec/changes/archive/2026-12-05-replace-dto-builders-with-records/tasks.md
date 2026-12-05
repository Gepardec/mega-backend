# Tasks

## 1. Characterization tests against the current builder DTOs

Each test follows `ZepAttendanceTest` (design D5): an inline JSON text block with every mapped field plus at least one unknown field, read with a plain `ObjectMapper` and `JavaTimeModule`, compared with the expected record. Write them before touching any DTO. Each must pass on the builder version.

- [x] 1.1 Add `ZepAbsenceTest`. Include the `type` field the builder had but never passed on. Verify it passes with `mvn test -Dtest=ZepAbsenceTest`.
- [x] 1.2 Add `ZepEmployeeTest` with populated `salutation` and `language` objects and `approval_date`. Verify it passes with `mvn test -Dtest=ZepEmployeeTest`.
- [x] 1.3 Add `ZepEmploymentPeriodTest`, `ZepRegularWorkingTimesTest` and `ZepReceiptAttachmentTest`. Verify they pass with `mvn test -Dtest='ZepEmploymentPeriodTest,ZepRegularWorkingTimesTest,ZepReceiptAttachmentTest'`.
- [x] 1.4 Add `ZepReceiptTest`, with a `date` in `yyyy-MM-dd HH:mm:ss` format and a second case where an unknown `payment_method` value reads as `null`. Verify it passes with `mvn test -Dtest=ZepReceiptTest`.
- [x] 1.5 Add `PersonioEmployeeDtoTest` in `personio/dto`, reading every attribute including the four `dynamic_*` ones. Verify it passes with `mvn test -Dtest=PersonioEmployeeDtoTest`.
- [x] 1.6 Extend `ZepAttendanceTest` with a case that has a populated `direction_of_travel` object. Verify it passes with `mvn test -Dtest=ZepAttendanceTest`.

## 2. Replace the builders with annotated record components

For each DTO: delete the nested `Builder` and the `@JsonCreator` builder constructor; put `@JsonProperty` and `@JsonFormat` on the record components (omit `@JsonProperty` where the JSON name equals the component name, design D1); put `@JsonIgnoreProperties(ignoreUnknown = true)` on the record (D2); leave component names and types unchanged.

- [x] 2.1 Convert the nested DTOs `ZepSalutation`, `ZepLanguage`, `ZepBillingType`, `ZepProjectEmployeeType` and `ZepAttendanceDirectionOfTravel`. Verify with `mvn test -Dtest='ZepEmployeeTest,ZepProjectTest,ZepProjectEmployeeTest,ZepAttendanceTest'`. If a single-component record binds in delegating mode, apply design D4 to that record only.
- [x] 2.2 Convert `ZepAttendance`, `ZepMeal`, `ZepProject`, `ZepProjectTask` and `ZepProjectEmployee`. Verify the existing tests pass unchanged with `mvn test -Dtest='ZepAttendanceTest,ZepMealTest,ZepProjectTest,ZepProjectTaskTest,ZepProjectEmployeeTest'`.
- [x] 2.3 Convert `ZepAbsence`, `ZepEmployee`, `ZepEmploymentPeriod`, `ZepRegularWorkingTimes`, `ZepReceipt` and `ZepReceiptAttachment`. Verify the group 1 tests pass unchanged with `mvn test -Dtest='ZepAbsenceTest,ZepEmployeeTest,ZepEmploymentPeriodTest,ZepRegularWorkingTimesTest,ZepReceiptTest,ZepReceiptAttachmentTest'`.
- [x] 2.4 Convert `PersonioEmployeeDto`. Verify with `mvn test -Dtest='PersonioEmployeeDtoTest,PersonioEmployeeAdapterTest'`.
- [x] 2.5 Verify no builder is left in the DTO packages: `grep -rn "Builder" src/main/java/com/gepardec/mega/hexagon/shared/adapter/outbound/{zep,personio}/dto` returns nothing.

## 3. Integration check

- [x] 3.1 Run the full code hygiene check `mvn package -Prewrite-check`. If it reports drift, fix it with `mvn rewrite:run` and re-run the check until the build passes.
