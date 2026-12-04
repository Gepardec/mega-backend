# Tasks

Write tests following the `java-junit` skill and the AGENTS.md conventions (Instancio, setting only the fields under test).

## 1. Rename ports and adapters (no behaviour change)

- [x] 1.1 Rename `WorkTimeAbsenceZepPort`/`WorkTimeAbsenceZepAdapter` → `ZepAbsencePort`/`ZepAbsenceAdapter`, `WorkTimeMealEntryZepPort`/`…Adapter` → `ZepMealEntryPort`/`ZepMealEntryAdapter`, `WorkTimeProjectTaskZepPort`/`…Adapter`/`…Mapper` → `ZepProjectTaskPort`/`ZepProjectTaskAdapter`/`ZepProjectTaskMapper`, and `ExpenseReceiptZepPort`/`…Adapter` → `ZepReceiptPort`/`ZepReceiptAdapter`, together with their tests. Verify that `mvn test` passes.
- [x] 1.2 Rename `WorkTimeRegularWorkingTimesZepPort`/`…Adapter`/`…Mapper` → `ZepRegularWorkingTimesPort`/`ZepRegularWorkingTimesAdapter`/`ZepRegularWorkingTimesMapper`, and move the port to `user/application/port/outbound`. Verify that `mvn test` passes, including `HexagonalArchitectureTest`.
- [x] 1.3 Change every ZEP port parameter that identifies an employee by `String` to `ZepUsername`, converting in the adapters. Verify that the adapter tests and their consumer tests pass. Commit group 1.

## 2. One attendance path

- [x] 2.1 Rename `WorkTimeBookingZepPort`/`…Adapter`/`…Mapper` → `ZepAttendancePort`/`ZepAttendanceAdapter`/`ZepAttendanceMapper`. Add `fetchBookingsAsync(ZepUsername, YearMonth)` → `Uni<WorkTimeBookings>`, and make the sync method return `WorkTimeBookings` (design decisions 1–2). Verify with adapter tests for both methods, including the 24:00 case.
- [x] 2.2 Before switching, compare the old and new report sums (ZEP `duration` vs. end − start) for at least three employees and two months on the ZEP test instance. Record the result in design.md under Risks. Verify that any difference beyond the 24:00 case is noted and has been decided with the user.
- [x] 2.3 Rebuild `WorkTimeEntry` and `WorkTimeReport.assemble` on bookings (design decision 3), and switch `GetWorkTimeReportService` and `WorkTimeScope` to `ZepAttendancePort.fetchBookingsAsync` with `ZepUsername` keys. Verify with the rewritten `WorkTimeEntryTest`, `WorkTimeReportTest` and `GetWorkTimeReportServiceTest`, covering the spec scenarios: booked span, 24:00 booking, journeys counted, bookings without a project left out, and unresolved projects counted in the month total.

## 3. One membership query

- [x] 3.1 Add `fetchMemberUsernames(int, YearMonth)` → `Set<ZepUsername>` and `fetchMemberUsernamesAsync` to `ZepProjectPort`, implemented in `ZepProjectAdapter`. Move the `ProjectMembershipAdapter` and membership `WorkTimeZepAdapterTest` cases into `ZepProjectAdapterTest` (deduplication, null usernames dropped), and verify they pass.
- [x] 3.2 Switch `GenerateMonthEndTasksService`, `PrematureMonthEndPreparationService`, `MonthEndEmployeeProjectContextService` and `GetWorkTimeReportService` to the new methods, comparing `ZepUsername` values. Verify that their service tests pass with unchanged expectations.

## 4. Remove the old paths

- [x] 4.1 Delete `WorkTimeZepPort`, `WorkTimeZepAdapter`, `WorkTimeZepAdapterTest`, `MonthEndProjectAssignmentPort`, `ProjectMembershipAdapter` and `WorkTimeAttendance`. Verify that `grep -rE "WorkTimeZepPort|WorkTimeAttendance|MonthEndProjectAssignmentPort|ProjectMembershipAdapter|WorkTime[A-Za-z]*ZepPort|ExpenseReceiptZep" src/` returns nothing, and that `mvn test` passes.

## 5. Code hygiene

- [x] 5.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes.
