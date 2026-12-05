## MODIFIED Requirements

### Requirement: EmploymentPeriods aggregate encapsulates a list of employment periods
The system SHALL provide an `EmploymentPeriods` record in the user domain model that wraps a `List<EmploymentPeriod>` and exposes temporal query methods. It SHALL provide a static `empty()` factory and a convenience single-period constructor.

#### Scenario: Empty aggregate is created
- **WHEN** `EmploymentPeriods.empty()` is called
- **THEN** an `EmploymentPeriods` with an empty list is returned

#### Scenario: Single-period convenience constructor
- **WHEN** `new EmploymentPeriods(singlePeriod)` is called
- **THEN** an `EmploymentPeriods` containing exactly that one period is returned
