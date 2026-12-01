# Spec Delta

## ADDED Requirements

### Requirement: Employee absences are queryable per month
The worktime BC SHALL provide the absences of a given employee and month as recorded in ZEP, one entry per absence day. Each entry SHALL carry the date, the absence type and whether the absence is approved in ZEP; unapproved absences SHALL still be returned, marked as not approved. The employee SHALL be identified in ZEP by their ZEP username. A request for an employee not active in the month SHALL fail as an unknown employee.

#### Scenario: Absences are returned for a known employee
- **WHEN** the absences are requested for an employee with ZEP absences in that month
- **THEN** the result contains one entry per absence day with the correct absence type

#### Scenario: Approval state is carried per absence
- **WHEN** an employee has one approved and one not approved ZEP absence in the month
- **THEN** the days of the approved absence are marked as approved and the days of the other absence are returned marked as not approved

#### Scenario: Empty list returned when employee has no absences
- **WHEN** the absences are requested for an employee with no ZEP absences in that month
- **THEN** the result is empty

#### Scenario: Unknown employee is rejected
- **WHEN** the absences are requested for an employee not active in that month
- **THEN** the request fails as an unknown employee

### Requirement: Absence types cover all ZEP absence categories
The worktime BC SHALL distinguish these absence types, each mapped from its ZEP absence code: `VACATION` (UB), `PAID_SICK_LEAVE` (KR), `HOME_OFFICE` (HO), `EXTERNAL_TRAINING` (EW), `MATERNITY_LEAVE` (KA), `NURSING` (PU), `COMPENSATORY_TIME_OFF` (FA), `CONFERENCE` (KO), `MATERNITY_PROTECTION` (MU), `FATHER_MONTH` (PA), `PAID_SPECIAL_LEAVE` (SU), `NON_PAID_VACATION` (UU). There is no fallback type: absences with an unrecognised ZEP code are skipped.

#### Scenario: ZEP absence code is mapped to an absence type
- **WHEN** a ZEP absence record with a known code is read
- **THEN** the resulting absence has the absence type mapped from that code

#### Scenario: Unknown ZEP absence codes are skipped
- **WHEN** a ZEP absence record with an unrecognised code is read
- **THEN** no absence is produced for that record

## REMOVED Requirements

### Requirement: The worktime BC exposes employee absences as a formal use case
**Reason**: The requirement named internal classes (use case, port, exception, Java types). It is replaced by "Employee absences are queryable per month", which states the same behaviour without them.
**Migration**: None. Behaviour is unchanged; see the replacing requirement.

### Requirement: AbsenceType enum covers all ZEP absence categories
**Reason**: The requirement named internal classes, a package and the ZEP adapter. It is replaced by "Absence types cover all ZEP absence categories", which keeps the same types and code mapping.
**Migration**: None. Behaviour is unchanged; see the replacing requirement.
