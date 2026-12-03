## ADDED Requirements

### Requirement: Project aggregate holds identity and master data
The `Project` aggregate SHALL hold a stable internal `ProjectId` (UUID), a ZEP numeric id (`zepId`), a unique `name`, a `startDate`, an optional `endDate`, a `billable` boolean flag, a `leistungsnachweisEnabled` boolean flag, and a set of `UserId` references representing project leads. The aggregate SHALL NOT hold any workflow state (that is the concern of a future capability).

#### Scenario: Project created from ZEP profile data
- **WHEN** `Project.create(ProjectId, ZepProjectProfile)` is called
- **THEN** a new immutable Project instance is returned with name, zepId, startDate, endDate, and billable populated from the profile
- **THEN** the leads set is empty
- **THEN** `leistungsnachweisEnabled` equals the profile's billability

#### Scenario: Project reconstituted from persisted state
- **WHEN** `new Project(id, zepId, name, startDate, endDate, billable, leistungsnachweisEnabled, leads)` is called with values that satisfy the billability rule for Leistungsnachweis
- **THEN** a new immutable Project instance is returned with all fields set as provided

### Requirement: Project state transitions return new instances
The `Project` aggregate SHALL be modeled as an immutable, record-oriented type. State transitions such as ZEP resync and project lead sync SHALL return new Project instances instead of mutating existing state.

#### Scenario: Existing project resynced from ZEP
- **WHEN** `Project.withSyncedZepData(ZepProjectProfile)` is called with updated profile data
- **THEN** a new Project instance is returned with updated name, startDate, endDate, and billable fields
- **THEN** the existing `ProjectId` and leads set are preserved

### Requirement: Leistungsnachweis flag is managed by MEGA
The `leistungsnachweisEnabled` flag is MEGA-managed (not sourced from ZEP). Its value on creation and its behavior on ZEP resync are governed by the requirement "Leistungsnachweis can only be enabled on billable projects". It SHALL be preserved across project lead sync. A dedicated state transition SHALL return a new Project instance with the flag set to a caller-provided value, subject to the same requirement.

#### Scenario: Leistungsnachweis flag is toggled
- **WHEN** `Project.withLeistungsnachweisEnabled(false)` is called on a project whose flag is `true`
- **THEN** a new Project instance is returned with `leistungsnachweisEnabled` set to `false`
- **THEN** all other fields, including `ProjectId` and leads, are preserved

## REMOVED Requirements

### Requirement: Project aggregate encapsulates identity and master data
**Reason**: It also defined the month-end project snapshot read model, which this change removes. Month-end works with the project aggregate directly.
**Migration**: Replaced by "Project aggregate holds identity and master data", "Project state transitions return new instances" and "Leistungsnachweis flag is managed by MEGA", which keep the aggregate rules and drop the snapshot read model.
