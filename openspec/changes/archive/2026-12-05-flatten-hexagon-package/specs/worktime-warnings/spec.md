## ADDED Requirements

### Requirement: Warning-type identifiers stay stable for frontend translations
The system SHALL identify every warning by a type from one fixed vocabulary. The identifiers SHALL stay unchanged so that the frontend translation keys built on them keep resolving.

#### Scenario: Vocabulary covers time, journey and booking-convention types
- **WHEN** the warning-type vocabulary is listed
- **THEN** the vocabulary covers the time-related types `OUTSIDE_CORE_WORKING_TIME`, `TIME_OVERLAP`, `NO_TIME_ENTRY`, `EMPTY_ENTRY_LIST`, `HOLIDAY`, `WEEKEND`, `WRONG_DOCTOR_APPOINTMENT`, `EXCESS_WORKING_TIME_PRESENT`, `MISSING_REST_TIME`, `MISSING_BREAK_TIME`, the journey-related types `BACK_MISSING`, `TO_MISSING`, `INVALID_WORKING_LOCATION`, `LOCATION_RELEVANT_SET`, `MEAL_ENTRY_MISSING`, and the booking-convention types `INTERNAL_NOTE_BILLABLE`, `INTERNAL_NOTE_MISSING`, `TRAVEL_ALLOWANCE_EXCEEDED`, `TRAVEL_ALLOWANCE_WRONG_PROJECT`

#### Scenario: Each calculator emits its stable warning-type identifier
- **WHEN** a time-related or journey-related rule produces a warning
- **THEN** the warning's type is one of the identifiers listed above, spelled exactly as listed

#### Scenario: Booking-convention rules emit their own identifiers
- **WHEN** the internal-note rules produce a warning
- **THEN** the warning's type is `INTERNAL_NOTE_BILLABLE` or `INTERNAL_NOTE_MISSING`

#### Scenario: The travel-allowance rules emit their own identifiers
- **WHEN** the travel-allowance rules produce a warning
- **THEN** the warning's type is `TRAVEL_ALLOWANCE_EXCEEDED` or `TRAVEL_ALLOWANCE_WRONG_PROJECT`

#### Scenario: The meal-entry rule emits its own identifier
- **WHEN** the meal-entry rule produces a warning
- **THEN** the warning's type is `MEAL_ENTRY_MISSING`

## REMOVED Requirements

### Requirement: The warning-type vocabulary is preserved from the legacy feature
**Reason**: It justified the identifiers by a legacy feature that no longer exists; restated as "Warning-type identifiers stay stable for frontend translations".
**Migration**: None; the identifiers are unchanged.
