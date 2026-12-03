## MODIFIED Requirements

### Requirement: UserRef is the canonical cross-module user reference
The shared kernel SHALL provide a `UserRef` record in `shared/domain/model/` with fields `UserId id`, `FullName fullName`, and `ZepUsername zepUsername`. Read models and REST responses SHALL reference users by identity and display data via `UserRef`. No module outside `user` SHALL declare its own projection or snapshot type for basic user identity data. The REST representation of `UserRef` SHALL include a `zepUrl` field containing a pre-assembled URL pointing to the employee's page in the ZEP web interface. `zepUrl` SHALL be assembled server-side by the REST adapter and SHALL be `null` when `zepUsername` is unavailable. Every REST response that carries a user reference SHALL fill in `zepUrl` according to this rule, regardless of which module produces the response.

#### Scenario: Monthend REST adapter enriches task entries with UserRef
- **WHEN** the monthend REST adapter maps a `MonthEndTask` to a status overview entry
- **THEN** the subject employee reference in the entry is of type `UserRef` from `shared/domain/model/`
- **THEN** no `MonthEndEmployee` or `MonthEndUserSnapshot` type exists in the monthend module

#### Scenario: User reference DTO includes a pre-assembled ZEP URL
- **WHEN** a `UserRef` is mapped to its REST DTO
- **THEN** the DTO includes a `zepUrl` field containing the full URL to the employee's page in ZEP
- **THEN** the URL is assembled from the configured ZEP origin and the employee's `zepUsername`

#### Scenario: User reference DTO zepUrl is null when zepUsername is absent
- **WHEN** a `UserRef` with a null `zepUsername` is mapped to its REST DTO
- **THEN** the `zepUrl` field in the DTO is `null`

#### Scenario: Work time report entries carry the employee's ZEP URL
- **WHEN** an authenticated caller retrieves an employee or project-lead work time report and an entry references an employee who has a ZEP username
- **THEN** that entry's `employee` object contains a `zepUrl` pointing to the employee's page in ZEP

#### Scenario: Worktime module references a user via UserRef
- **WHEN** a `WorkTimeEntry` carries a reference to an employee
- **THEN** the reference type is `UserRef` from `shared/domain/model/`
- **THEN** no `WorkTimeEmployee` or `WorkTimeUserSnapshot` type exists in the worktime module

## ADDED Requirements

### Requirement: Month-scoped reads consider only users and projects active in that month
When a feature resolves users or projects for a payroll month, it SHALL consider only users with an employment period covering that month and projects whose date range overlaps that month. A user or project that is not active in the month SHALL be treated as not found for that month.

#### Scenario: Inactive employee gets no month-end tasks
- **WHEN** month-end tasks are generated for a month and a stored user has no employment period covering that month
- **THEN** no month-end task is generated with that user as subject employee

#### Scenario: Project that ended before the month gets no month-end tasks
- **WHEN** month-end tasks are generated for a month and a stored project ended before that month started
- **THEN** no month-end task is generated for that project

#### Scenario: Work time data of an inactive employee is not found
- **WHEN** an authenticated caller requests the hours summary of an employee for a month in which the employee has no employment period
- **THEN** the API responds as for an unknown employee

## REMOVED Requirements

### Requirement: Ports returning users or projects across module boundaries expose only active records
**Reason**: The month-scoped ports this requirement governed are removed. Features read users and projects through their repositories, and activeness is decided by the aggregates' own rule. The behaviour that callers can observe is kept by the new requirement "Month-scoped reads consider only users and projects active in that month".
**Migration**: Use the repositories' month-scoped bulk reads for "all active in month", or the aggregate's own activeness rule after a single lookup by id.
