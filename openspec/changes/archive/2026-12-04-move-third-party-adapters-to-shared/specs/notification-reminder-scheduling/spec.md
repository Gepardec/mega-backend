## MODIFIED Requirements

### Requirement: OfficeCalendarUtil is available in the hexagon shared domain
The system SHALL relocate `OfficeCalendarUtil` to `hexagon/shared/domain/util/` so it is accessible to any hexagon topic without depending on the legacy package. The utility SHALL remain a pure static utility with no external dependencies.

#### Scenario: ReminderSchedulePolicy uses the shared OfficeCalendarUtil
- **WHEN** `ReminderSchedulePolicy` performs working-day calculations
- **THEN** it uses `OfficeCalendarUtil` from `hexagon/shared/domain/util/`
