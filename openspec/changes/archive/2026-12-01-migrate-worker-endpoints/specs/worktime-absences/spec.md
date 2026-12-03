# Spec Delta

## MODIFIED Requirements

### Requirement: The worktime BC exposes employee absences as a formal use case
The system SHALL provide `GetEmployeeAbsencesUseCase` in the `worktime` BC returning `List<Absence>` for a given `UserId` and `YearMonth`. Each `Absence` SHALL carry a `LocalDate` (the absence date), an `AbsenceType`, and whether the absence is approved in ZEP. Unapproved absences SHALL still be returned, marked as not approved. The use case SHALL resolve the employee's ZEP username via `WorkTimeUserSnapshotPort` before delegating to the ZEP outbound port. If no user is found for the given `UserId` and month, the use case SHALL throw `WorkTimeUserNotFoundException`.

#### Scenario: Absences are returned for a known employee
- **WHEN** `GetEmployeeAbsencesUseCase.getAbsences(employeeId, month)` is called for an employee with ZEP absences in that month
- **THEN** the result contains one `Absence` per absence day with the correct `AbsenceType`

#### Scenario: Approval state is carried per absence
- **WHEN** an employee has one approved and one not approved ZEP absence in the month
- **THEN** the days of the approved absence are marked as approved and the days of the other absence are returned marked as not approved

#### Scenario: Empty list returned when employee has no absences
- **WHEN** `GetEmployeeAbsencesUseCase.getAbsences(employeeId, month)` is called for an employee with no ZEP absences in that month
- **THEN** the result is an empty list

#### Scenario: Unknown employee raises WorkTimeUserNotFoundException
- **WHEN** `GetEmployeeAbsencesUseCase.getAbsences(employeeId, month)` is called for a UserId not active in that month
- **THEN** `WorkTimeUserNotFoundException` is thrown
