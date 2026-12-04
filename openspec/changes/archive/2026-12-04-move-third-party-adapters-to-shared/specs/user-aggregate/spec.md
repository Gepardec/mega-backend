## REMOVED Requirements

### Requirement: User BC queries month-end task completion via an outbound port
**Reason**: The dedicated port was removed when cross-context bridge ports were removed. The release-date auto-update reads month-end tasks directly.
**Migration**: The behaviour is specified by "Release dates are auto-updated once all month-end tasks are complete" in the release-date auto-update spec.
