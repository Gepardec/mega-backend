# Worktime Absences

## Purpose

Defines which absences the worktime bounded context reads for an employee and month, how unknown employees are handled, and how ZEP absence codes map to absence types.

## Requirements

### Requirement: Absence types cover all ZEP absence categories
The worktime BC SHALL distinguish these absence types, each mapped from its ZEP absence code: `VACATION` (UB), `PAID_SICK_LEAVE` (KR), `HOME_OFFICE` (HO), `EXTERNAL_TRAINING` (EW), `MATERNITY_LEAVE` (KA), `NURSING` (PU), `COMPENSATORY_TIME_OFF` (FA), `CONFERENCE` (KO), `MATERNITY_PROTECTION` (MU), `FATHER_MONTH` (PA), `PAID_SPECIAL_LEAVE` (SU), `NON_PAID_VACATION` (UU). There is no fallback type: absences with an unrecognised ZEP code are skipped.

#### Scenario: ZEP absence code is mapped to an absence type
- **WHEN** a ZEP absence record with a known code is read
- **THEN** the resulting absence has the absence type mapped from that code

#### Scenario: Unknown ZEP absence codes are skipped
- **WHEN** a ZEP absence record with an unrecognised code is read
- **THEN** no absence is produced for that record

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
