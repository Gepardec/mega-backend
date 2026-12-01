# Project Aggregate

## Purpose

Defines the `Project` aggregate root within the hexagonal domain. A Project represents locally persisted project master data synchronized from ZEP, including identity, scheduling metadata, billability, and lead references used by downstream month-end workflows.

## Requirements

### Requirement: Project aggregate encapsulates identity and master data
The `Project` aggregate SHALL be modeled as an immutable, record-oriented type holding a stable internal `ProjectId` (UUID), a ZEP numeric id (`zepId`), a unique `name`, a `startDate`, an optional `endDate`, a `billable` boolean flag, a `leistungsnachweisEnabled` boolean flag, and a set of `UserId` references representing project leads. State transitions such as ZEP resync and project lead sync SHALL return new Project instances instead of mutating existing state. The aggregate SHALL NOT hold any workflow state (that is the concern of a future capability).

The `leistungsnachweisEnabled` flag is MEGA-managed (not sourced from ZEP). Its value on creation and its behavior on ZEP resync are governed by the requirement "Leistungsnachweis can only be enabled on billable projects". It SHALL be preserved across project lead sync. A dedicated state transition SHALL return a new Project instance with the flag set to a caller-provided value, subject to the same requirement.

`MonthEndProjectSnapshot` — the monthend-specific read model derived from `Project` — SHALL carry `{ ProjectId id, int zepId, String name, boolean billable, boolean leistungsnachweisEnabled, Set<UserId> leadIds }` only. It SHALL NOT carry `startDate` or `endDate`; activeness filtering for a given month SHALL be enforced in the adapter before returning the snapshot to the application layer.

#### Scenario: Project created from ZEP profile data
- **WHEN** `Project.create(ProjectId, ZepProjectProfile)` is called
- **THEN** a new immutable Project instance is returned with name, zepId, startDate, endDate, and billable populated from the profile
- **THEN** the leads set is empty
- **THEN** `leistungsnachweisEnabled` equals the profile's billability

#### Scenario: Project reconstituted from persisted state
- **WHEN** `new Project(id, zepId, name, startDate, endDate, billable, leistungsnachweisEnabled, leads)` is called with values that satisfy the billability rule for Leistungsnachweis
- **THEN** a new immutable Project instance is returned with all fields set as provided

#### Scenario: Existing project resynced from ZEP
- **WHEN** `Project.withSyncedZepData(ZepProjectProfile)` is called with updated profile data
- **THEN** a new Project instance is returned with updated name, startDate, endDate, and billable fields
- **THEN** the existing `ProjectId` and leads set are preserved

#### Scenario: Leistungsnachweis flag is toggled
- **WHEN** `Project.withLeistungsnachweisEnabled(false)` is called on a project whose flag is `true`
- **THEN** a new Project instance is returned with `leistungsnachweisEnabled` set to `false`
- **THEN** all other fields, including `ProjectId` and leads, are preserved

#### Scenario: MonthEndProjectSnapshot does not carry date range fields
- **WHEN** `MonthEndProjectSnapshot` is constructed
- **THEN** it contains `id`, `zepId`, `name`, `billable`, `leistungsnachweisEnabled`, and `leadIds` only
- **THEN** no `startDate` or `endDate` field exists on `MonthEndProjectSnapshot`

### Requirement: ZepProjectProfile carries billability
The `ZepProjectProfile` value object SHALL include a `billable` boolean field derived from the ZEP `billingType.id`. A project is billable when `billingType.id` is 1 (BILLABLE) or 2 (BILLABLE_FIXED). A null `billingType` SHALL be treated as non-billable.

#### Scenario: Billable project profile derived from ZEP billing type id 1
- **WHEN** `ZepProject.billingType.id()` is 1
- **THEN** `ZepProjectProfile.billable` is true

#### Scenario: Billable project profile derived from ZEP billing type id 2
- **WHEN** `ZepProject.billingType.id()` is 2
- **THEN** `ZepProjectProfile.billable` is true

#### Scenario: Non-billable project profile derived from ZEP billing type id 3 or 4
- **WHEN** `ZepProject.billingType.id()` is 3 or 4
- **THEN** `ZepProjectProfile.billable` is false

#### Scenario: Missing billing type defaults to non-billable
- **WHEN** `ZepProject.billingType` is null
- **THEN** `ZepProjectProfile.billable` is false

### Requirement: Project identity is stable across syncs
The `ProjectId` (UUID) SHALL be generated once on first creation and never changed by subsequent syncs. `zepId` SHALL serve as the lookup key when checking whether a project already exists.

#### Scenario: Existing project retains its UUID on re-sync
- **WHEN** a project with an existing `zepId` is synced again
- **THEN** the `ProjectId` is not regenerated
- **THEN** sync derives a new Project instance while preserving the existing `ProjectId`

### Requirement: Project leads are a set of UserId references
The `leads` field SHALL be a `Set<UserId>` carried directly on the `Project` aggregate. The `Project` aggregate SHALL NOT hold raw UUID collections or references to full `User` objects. Lead replacement during project lead sync SHALL return a new Project instance with the resolved `UserId` values. Lead replacement SHALL preserve the `leistungsnachweisEnabled` flag.

#### Scenario: Project has no leads after initial sync
- **WHEN** a project is first created via `SyncProjectsUseCase`
- **THEN** its leads set is empty

#### Scenario: Leads are set by project lead sync
- **WHEN** `SyncProjectLeadsUseCase` resolves lead usernames for a project
- **THEN** the project's leads set is replaced with the resolved `UserId` values on a new Project instance
- **THEN** the `leistungsnachweisEnabled` flag is preserved on the new instance

### Requirement: Project is decoupled from Quarkus and JPA infrastructure
The `Project` aggregate and its supporting value objects (`ZepProjectProfile`) SHALL NOT import or depend on any Quarkus, CDI, or JPA annotations. `ProjectId` is now a shared kernel type and is imported from `com.gepardec.mega.hexagon.shared.domain.model`.

#### Scenario: Project class has no framework imports
- **WHEN** `Project.java` is compiled
- **THEN** it imports only from `com.gepardec.mega.hexagon.project`, `com.gepardec.mega.hexagon.shared.domain.model`, `java.*`, and standard libraries

### Requirement: Leistungsnachweis can only be enabled on billable projects
A non-billable project SHALL always have Leistungsnachweis disabled. No project SHALL exist with Leistungsnachweis enabled while it is non-billable, either in memory or in storage.

The flag SHALL follow billability as follows:
- **Creation:** a billable project starts with Leistungsnachweis enabled (opt-out default). A non-billable project starts with it disabled.
- **ZEP resync, project stays billable:** the flag keeps its current value.
- **ZEP resync, billable project becomes non-billable:** the flag SHALL be disabled.
- **ZEP resync, non-billable project becomes billable again:** the flag SHALL be enabled (opt-out default). An opt-out made before the project became non-billable is not remembered.

Enabling Leistungsnachweis on a non-billable project SHALL be rejected with a project domain error. Disabling it on a non-billable project SHALL be accepted and leave the flag disabled.

Changes to the flag caused by these rules follow the month-end generation-time rule: they only affect later generation runs and never change month-end tasks that were already generated.

#### Scenario: New billable project starts with Leistungsnachweis enabled
- **WHEN** project sync creates a project from ZEP data that marks it billable
- **THEN** the stored project has Leistungsnachweis enabled

#### Scenario: New non-billable project starts with Leistungsnachweis disabled
- **WHEN** project sync creates a project from ZEP data that marks it non-billable
- **THEN** the stored project has Leistungsnachweis disabled

#### Scenario: Lead's opt-out survives resync while the project stays billable
- **WHEN** a lead has disabled Leistungsnachweis on a billable project and a later ZEP resync still marks the project billable
- **THEN** the project keeps Leistungsnachweis disabled

#### Scenario: Project becoming non-billable loses Leistungsnachweis
- **WHEN** a billable project with Leistungsnachweis enabled is resynced from ZEP data that marks it non-billable
- **THEN** the stored project has Leistungsnachweis disabled

#### Scenario: Project becoming billable again gets Leistungsnachweis re-enabled
- **WHEN** a non-billable project is resynced from ZEP data that marks it billable
- **THEN** the stored project has Leistungsnachweis enabled
- **THEN** this holds even if a lead had disabled Leistungsnachweis before the project became non-billable

#### Scenario: Enabling Leistungsnachweis on a non-billable project is rejected
- **WHEN** Leistungsnachweis is enabled on a non-billable project
- **THEN** the change is rejected with a project domain error
- **THEN** the project keeps Leistungsnachweis disabled

#### Scenario: Disabling Leistungsnachweis on a non-billable project is accepted
- **WHEN** Leistungsnachweis is disabled on a non-billable project
- **THEN** the change is accepted and the project keeps Leistungsnachweis disabled

#### Scenario: Stored data follows the rule
- **WHEN** the stored projects are inspected after this change is deployed, including projects stored before it
- **THEN** no non-billable project is stored with Leistungsnachweis enabled
- **THEN** every billable project stored before this change keeps its existing Leistungsnachweis value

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
