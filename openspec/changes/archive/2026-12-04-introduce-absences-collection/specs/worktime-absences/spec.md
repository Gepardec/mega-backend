## REMOVED Requirements

### Requirement: Employee absences are queryable per month
**Reason**: Absences are no longer offered as a query of their own; nothing used it. Reading absences from ZEP stays and is described by "Employee absences are read from ZEP per month". The unknown-employee rejection was specific to the removed query; every remaining consumer resolves the employee itself.
**Migration**: None. No caller or REST endpoint exposed the query.

## ADDED Requirements

### Requirement: Employee absences are read from ZEP per month
The worktime BC SHALL read the absences of a given employee and month as recorded in ZEP, one entry per absence day. Each entry SHALL carry the date, the absence type and whether the absence is approved in ZEP. Unapproved absences SHALL still be read, marked as not approved, so that each consumer decides whether approval matters. The employee SHALL be identified in ZEP by their ZEP username.

#### Scenario: Absences are read for an employee
- **WHEN** the absences are read for an employee with ZEP absences in that month
- **THEN** the result contains one entry per absence day with the correct absence type

#### Scenario: Approval state is carried per absence
- **WHEN** an employee has one approved and one not approved ZEP absence in the month
- **THEN** the days of the approved absence are marked as approved and the days of the other absence are returned marked as not approved

#### Scenario: No absences yield an empty result
- **WHEN** the absences are read for an employee with no ZEP absences in that month
- **THEN** the result is empty
