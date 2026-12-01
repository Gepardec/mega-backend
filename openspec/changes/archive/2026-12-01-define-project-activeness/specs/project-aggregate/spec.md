# Spec Delta

## ADDED Requirements

### Requirement: Project activeness is determined by its date range
A project SHALL be active in a month when its start date is on or before the last day of that month and it either has no end date or its end date is on or after the first day of that month. Overlapping the month by a single day is enough. A project without an end date SHALL stay active in every month from its start month on.

#### Scenario: Project overlapping only part of a month is active in it
- **WHEN** a project runs from 2024-03-15 to 2024-04-15
- **THEN** it is active in 2024-03 and 2024-04
- **THEN** it is not active in 2024-02 or 2024-05

#### Scenario: Boundary days count as overlap
- **WHEN** a project starts on 2024-03-31 and another project ends on 2024-03-01
- **THEN** both projects are active in 2024-03

#### Scenario: Open-ended project stays active
- **WHEN** a project started on 2024-03-01 and has no end date
- **THEN** it is active in 2024-03 and in every later month

### Requirement: ZEP project status does not affect activeness
The ZEP project status, including whether the project is still bookable, SHALL NOT affect whether a project is active in a month. A project ends only through its end date.

#### Scenario: Locked project without end date stays active
- **WHEN** a project is locked in ZEP (status not bookable) and has no end date
- **THEN** it is active in every month from its start month on
- **THEN** month-end tasks are still generated for it

#### Scenario: Setting an end date ends the project
- **WHEN** a project lead sets the end date of a project in ZEP to 2026-11-30 and the change has been synced
- **THEN** the project is active in 2026-11
- **THEN** the project is not active in 2026-12, and no month-end tasks are generated for it for 2026-12
