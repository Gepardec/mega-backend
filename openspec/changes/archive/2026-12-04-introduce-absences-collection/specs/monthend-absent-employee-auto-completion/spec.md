## MODIFIED Requirements

### Requirement: Only qualifying absences count towards a fully absent month
Month-end SHALL decide whether an employee was absent for an entire month from the employee's ZEP absences in that month. Only absences approved in ZEP SHALL count. Home office and external training SHALL NOT count as absences for this decision; every other absence type SHALL count.

#### Scenario: Home office does not count as absence
- **WHEN** the absent-employee auto-completion runs for an employee whose only ZEP absences in the month are home office days covering every working day
- **THEN** the employee's open month-end tasks remain open
- **THEN** no clarification is created for the employee

#### Scenario: Vacation counts as absence
- **WHEN** the absent-employee auto-completion runs for an employee on approved vacation on every working day of the month
- **THEN** the employee's open month-end tasks are completed by the system

#### Scenario: Unapproved absence does not count
- **WHEN** the absent-employee auto-completion runs for an employee whose vacation covers every working day of the month but is not approved in ZEP
- **THEN** the employee's open month-end tasks remain open
- **THEN** no clarification is created for the employee

#### Scenario: One unapproved day prevents auto-completion
- **WHEN** the absent-employee auto-completion runs for an employee with approved absences on every working day except one, where the absence is not approved in ZEP
- **THEN** the employee's open month-end tasks remain open

#### Scenario: Employee without ZEP username is not treated as absent
- **WHEN** the absent-employee auto-completion runs for an active user who has no ZEP username
- **THEN** the user's open month-end tasks remain open
- **THEN** the run continues for the remaining users
