# Tasks

## 1. Personio access in the user BC

- [x] 1.1 Reshape `user.domain.model.PersonioProfile` to `(guildLead, internalProjectLead, hasCompanyCreditCard)`. Add `Optional<PersonioProfile> findProfileByEmail(Email)` and `Optional<BigDecimal> findAvailableVacationDays(PersonioId)` to `PersonioEmployeePort`. Verify with `mvn compile`.
- [x] 1.2 Change `AbsenceBalanceResponse.availableBalance` to `BigDecimal`. Implement both methods in `PersonioEmployeeAdapter`:
  - credit card: `Ja` means true; missing or other values mean false
  - blank leads become `null`
  - balance entry id `104066`
  - Personio errors are logged at WARN and returned as `Optional.empty()`

  Verify with `PersonioEmployeeAdapterTest` cases for: profile found, no record, blank leads, missing credit-card attribute, fractional balance `12.5`, no paid-vacation entry, and client failure.

## 2. Leaders endpoint (user BC)

- [x] 2.1 Add `GET /users/me/leaders` to `openapi/paths/user.yaml` and its response schema to `openapi/schemas/user.yaml` as sketched in design D10 (tag `User`, `bearerAuth`, `200`/`401`/`403`), and add the root `$ref` in `openapi.yaml`. Verify that the generated `UserApi` has the new method after `mvn compile` and that path, fields and nullability match D10.
- [x] 2.2 Add `GetOwnLeadersUseCase` and `GetOwnLeadersService` (returning empty leaders when Personio has no record), and implement the resource method in `UserResource` with `@MegaRolesAllowed(Role.EMPLOYEE)` and a MapStruct mapping. Verify with `GetOwnLeadersServiceTest` and `UserResourceTest` cases matching the `user-rest-api` delta scenarios (200 with names, null lead, unknown to Personio, 403, 401).

## 3. Worktime building blocks

- [x] 3.1 Add `approved` to `worktime.domain.model.Absence` and map ZEP's `approved` (null means false) in `WorkTimeAbsenceZepAdapter`. Update existing callers and tests without changing their behaviour. Verify with `WorkTimeAbsenceZepAdapterTest` (approved, not approved, null) and the green month-end and warning test suites.
- [x] 3.2 Add `AbsenceType.reducesTargetHours()` (false for `HOME_OFFICE`, `CONFERENCE`, `EXTERNAL_TRAINING`, `COMPENSATORY_TIME_OFF`) and `ProjectBooking.isDoctorVisit()` (process `233`). Verify with parameterized unit tests covering every `AbsenceType` value, plus doctor and non-doctor bookings.
- [x] 3.3 Add `Optional<Map<LocalDate, Duration>> expectedWorkingHours(UserId, YearMonth)` to `WorkTimeExpectedWorkingDaysPort` and implement it in `WorkTimeExpectedWorkingDaysAdapter`, using the regular working time valid on each day. Verify with `WorkTimeExpectedWorkingDaysAdapterTest` cases: 7.5 h kept, change in the middle of the month, holiday excluded, employment starting mid-month, no regular working times returns empty.
- [x] 3.4 Add `WorkTimeVacationBalancePort` with `WorkTimeVacationBalanceAdapter`, which loads the user and calls `PersonioEmployeePort.findAvailableVacationDays`. Without a Personio id it returns empty. Verify with an adapter unit test.
- [x] 3.5 Add a reusable payroll-month evaluation-day helper in the worktime application layer (past month → last day, current month → today from the injected `Clock`, future month → none). Verify with unit tests using a fixed `Clock`.

## 4. Absence summary (worktime)

- [x] 4.1 Add `GET /worktime/absence-summary/{payrollMonth}` and its response schema to the worktime OpenAPI files as sketched in design D10. Verify that the generated `WorkTimeApi` has the new method after `mvn compile` and that path, fields and nullability match D10.
- [x] 4.2 Implement the `AbsenceSummary` model and `AbsenceSummaryCalculator` domain service:
  - approved absences only, on expected working days
  - per-type counts excluding home office
  - each day counted once per type
  - doctor hours summed
  - vacation balance passed through

  Verify with `AbsenceSummaryCalculatorTest` covering every scenario of the `worktime-absence-summary` spec.
- [x] 4.3 Implement `GetEmployeeAbsenceSummaryUseCase` and its service. It resolves the user (throwing `WorkTimeUserNotFoundException` when the user is not active) and loads absences, expected days, bookings and vacation balance through ports. Verify with a Mockito service test, including the unknown-employee case and the unknown-vacation-balance case.
- [x] 4.4 Implement the absence summary resource method in `WorkTimeResource` with a MapStruct mapping. Verify with `WorkTimeResourceTest` cases for 200 with all fields, null `availableVacationDays`, 400, 403 and 404.

## 5. Office-day summary (worktime)

- [x] 5.1 Add `GET /worktime/office-day-summary/{payrollMonth}` and its response schema to the worktime OpenAPI files as sketched in design D10. Verify that the generated `WorkTimeApi` has the new method after `mvn compile` and that path, fields and nullability match D10.
- [x] 5.2 Implement the `OfficeDaySummary` model and `OfficeDaySummaryCalculator`:
  - office days = expected days minus days covered by any approved absence
  - home-office days counted on expected days
  - Fridays in the office

  Verify with `OfficeDaySummaryCalculatorTest` covering every scenario of the `worktime-office-day-summary` spec (October 2026 examples).
- [x] 5.3 Implement `GetEmployeeOfficeDaySummaryUseCase` and its service. Verify with a Mockito service test, including the unknown-employee case.
- [x] 5.4 Implement the office-day summary resource method in `WorkTimeResource` with a MapStruct mapping. Verify with `WorkTimeResourceTest` cases for 200, 400, 403 and 404.

## 6. Hours summary (worktime)

- [x] 6.1 Add `GET /worktime/hours-summary/{payrollMonth}` and its response schema to the worktime OpenAPI files as sketched in design D10. Verify that the generated `WorkTimeApi` has the new method after `mvn compile` and that path, fields and nullability match D10.
- [x] 6.2 Implement the `HoursSummary` model and `HoursSummaryCalculator`:
  - total and billable hours over the month
  - billable percentage, rounded `HALF_UP` to 2 decimals, 0 when there are no hours
  - overtime = worked hours up to the evaluation day minus target hours from the expected hours, with approved target-reducing absences counted once per day
  - unknown overtime without expected hours

  Verify with `HoursSummaryCalculatorTest` covering every scenario of the `worktime-hours-summary` spec.
- [x] 6.3 Implement `GetEmployeeHoursSummaryUseCase` and its service, using the evaluation-day helper from 3.5. Verify with a Mockito service test using a fixed `Clock` for past, current and future months, and the unknown-employee case.
- [x] 6.4 Implement the hours summary resource method in `WorkTimeResource` with a MapStruct mapping. Verify with `WorkTimeResourceTest` cases for 200, null `overtimeHours`, 400, 403 and 404.

## 7. Expense BC

- [x] 7.1 Add the `Expense` tag to `openapi.yaml`, create `openapi/paths/expense.yaml` and `openapi/schemas/expense.yaml` with `GET /expenses/receipt-summary/{payrollMonth}` as sketched in design D10, and add the root `$ref`. Verify that `ExpenseApi` is generated by `mvn compile` and that path, fields and nullability match D10.
- [x] 7.2 Create the `hexagon.expense` domain:
  - `Receipt`, `PaymentMethod`, `ReceiptSummary`
  - `ReceiptSummaryCalculator`
  - `ExpenseException` and `ExpenseEmployeeNotFoundException`

  Verify with `ReceiptSummaryCalculatorTest` covering the counting, unknown payment method, missing attachment and all-zero scenarios of `expense-receipt-summary`.
- [x] 7.3 Add the outbound ports `ExpenseReceiptZepPort`, `ExpenseEmployeeSnapshotPort` and `ExpenseCreditCardPort`, and their adapters:
  - receipts: the legacy `ReceiptService`, filtered by ZEP username, with the attachment check in the adapter
  - employee: `UserRepository` with an active-in-month check
  - credit card: `PersonioEmployeePort.findProfileByEmail`

  Verify with adapter unit tests (receipts of other employees dropped, no filename → no attachment, empty attachment response → no attachment, `privat` → private, other → company).
- [x] 7.4 Implement `GetReceiptSummaryUseCase` and `GetReceiptSummaryService`. Verify with a Mockito service test, including unknown employee and unknown credit card.
- [x] 7.5 Implement `ExpenseResource implements ExpenseApi` with `@MegaRolesAllowed(Role.EMPLOYEE)`, a MapStruct `ExpenseRestMapper`, payroll-month parsing to 400, and `ExpenseDomainExceptionMapper` (employee not found → 404). Verify with `ExpenseResourceTest` cases for 200, null `hasCompanyCreditCard`, 400, 401, 403 and 404.

## 8. Remove the legacy worker path

- [x] 8.1 Delete `WorkerResource`, `WorkerResourceImpl`, the six worker DTOs and their mappers, and the tests for them. Verify with `mvn compile` and a search showing no remaining `/worker` path in `src/main`.
- [x] 8.2 Delete the legacy code the worker path alone used, checking each candidate with a usage search first:
  - `MonthlyReportService(Impl)` and `Attendances`
  - `PersonioEmployeesService(Impl)`
  - the bill, project-summary, doctor-time and billable methods on `ZepService` and its REST and SOAP implementations
  - the Friday and overtime helpers and their legacy models and tests

  Keep anything that still has another caller. Verify with `mvn test` passing and a search showing none of the deleted symbols remain.

## 9. Integration checks

- [x] 9.1 Run `mvn test` and verify that `ArchitectureTest`, `HexagonalArchitectureTest` and all REST and service tests pass.
- [x] 9.2 Start `mvn quarkus:dev`, open the generated OpenAPI document, and verify that the four new paths, the `Expense` tag and the absence of `/worker/*` are all visible.

## 10. Code hygiene

- [x] 10.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and re-run the check until the build passes.

## Workflow follow-up

- The v2 frontend replaces `WorkerApiService` with calls to the new endpoints and is released together with this backend change (outside this repository).
