## MODIFIED Requirements

### Requirement: RegularWorkingTimes aggregate encapsulates a list of regular working times
The system SHALL provide a `RegularWorkingTimes` record in the user domain model that wraps a `List<RegularWorkingTime>` and exposes temporal query methods. It SHALL provide a static `empty()` factory and a convenience single-entry constructor. It SHALL NOT depend on `commons-collections4`; standard Java list operations SHALL be used instead.

#### Scenario: Empty aggregate is created
- **WHEN** `RegularWorkingTimes.empty()` is called
- **THEN** a `RegularWorkingTimes` with an empty list is returned

#### Scenario: Single-entry convenience constructor
- **WHEN** `new RegularWorkingTimes(singleEntry)` is called
- **THEN** a `RegularWorkingTimes` containing exactly that one entry is returned
