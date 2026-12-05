# Tasks

Write tests following the `java-junit` skill and the AGENTS.md conventions (Instancio, setting only the fields under test). Each group ends with a green `mvn test` for the test classes it touched.

## 1. Remove the unused absences use case

- [x] 1.1 Delete `GetEmployeeAbsencesUseCase`, `GetEmployeeAbsencesService` and `GetEmployeeAbsencesServiceTest` (design decision 2); verify that no reference remains (`grep -r GetEmployeeAbsences src` is empty) and that `mvn test-compile` passes

## 2. The `Absences` value object

- [x] 2.1 Add `record Absences(List<Absence> values) implements Iterable<Absence>` in `worktime/domain/model`, with the operations from design decision 1 (`approved`, `on`, `ofType`, `excluding`, `reducingTargetHours`, `dates`, `datesByType`) and the constructor guards and immutable copy that `WorkTimeBookings` has; verify with `AbsencesTest` covering:
  - each operation, including the empty collection
  - duplicate days of different types in `datesByType`
  - rejection of a null list and of null elements
  - immutability of `values`
- [x] 2.2 Change `WorkTimeAbsenceZepPort.fetchAbsencesForEmployee` and `WorkTimeAbsenceZepAdapter` to return `Absences`, and update the five callers to compile by passing `absences.values()` where they still take a list; verify that `WorkTimeAbsenceZepAdapterTest` passes with assertions on the returned `Absences` and that `mvn test-compile` passes

## 3. Summary calculators use `Absences`

- [x] 3.1 Change `OfficeDaySummaryCalculator.calculate` to take `Absences` and express its filtering as in design decision 3; update `GetEmployeeOfficeDaySummaryService`; verify that `OfficeDaySummaryCalculatorTest` and `GetEmployeeOfficeDaySummaryServiceTest` pass with unchanged expected results
- [x] 3.2 Change `AbsenceSummaryCalculator.calculate` to take `Absences` and use `approved().on(...).datesByType()`; update `GetEmployeeAbsenceSummaryService`; verify that `AbsenceSummaryCalculatorTest` and `GetEmployeeAbsenceSummaryServiceTest` pass with unchanged expected results
- [x] 3.3 Change `HoursSummaryCalculator.calculate` to take `Absences` and use `approved().reducingTargetHours().dates()` for the target-free days; update `GetEmployeeHoursSummaryService`; verify that `HoursSummaryCalculatorTest` and `GetEmployeeHoursSummaryServiceTest` pass with unchanged expected results

## 4. No-time-entry warning counts only approved absences

- [x] 4.1 Replace `excusedDates` in `WorkTimeEvaluation` with `absences: Absences`. `NoEntryWarningCalculator` derives the excused days as `absences.approved().excluding(HOME_OFFICE).dates()`, and `GetEmployeeWarningsService` passes the fetched `Absences` through unchanged (design decision 5). Verify:
  - `NoEntryWarningCalculatorTest` has a new case "a day covered only by an unapproved vacation is flagged"
  - its existing cases now use approved absences
  - `WorkTimeEvaluationTest`, `WorkTimeWarningEvaluatorTest`, `GetEmployeeWarningsServiceTest` and `WarningRuleSettingsFlowTest` pass

## 5. Month-end counts only approved absences

- [x] 5.1 Change `FullMonthAbsencePolicy.qualifyingAbsentDays` and `isAbsentEveryWorkingDay` to take `Absences` and filter with `approved().excluding(NON_QUALIFYING_ABSENCE_TYPES)` (design decision 4); update `CompleteTasksForAbsentEmployeeService`. Verify that `FullMonthAbsencePolicyTest` gets new cases "unapproved vacation covering the month does not qualify" and "one unapproved day prevents a full-month absence", and that its existing cases use approved absences
- [x] 5.2 Add a case to `CompleteTasksForAbsentEmployeeServiceTest` where the port returns unapproved absences covering every working day; verify that no task is completed, no clarification is created and the result is empty

## 6. Code hygiene

- [x] 6.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and re-run the check until the build passes, including `HexagonalArchitectureTest`
