# Spec Delta

## MODIFIED Requirements

### Requirement: Generation creates project-owned month-end tasks with eligible leads
The system SHALL generate project-owned month-end tasks for active projects. It MUST create one `PROJECT_LEAD_REVIEW` task per active assigned employee and one `ABRECHNUNG` task per billable project that has at least one person assigned in the generated month, each with the eligible project leads captured at generation time. For `ABRECHNUNG`, every project assignment that overlaps the generated month SHALL count, whether or not the assigned person is active. A billable project without any assignment in the generated month SHALL NOT get an `ABRECHNUNG` task. It MUST create one `LEISTUNGSNACHWEIS` task per active assigned employee on a billable project **whose `leistungsnachweisEnabled` flag is true** and that has at least one active lead, with the active project coordinators captured at generation time as its eligible actors. Project leads SHALL NOT be eligible actors on newly generated `LEISTUNGSNACHWEIS` tasks unless they are also project coordinators.

A project coordinator is a user holding the project coordinator role who is active in the generated month. Every active project coordinator SHALL be an eligible actor on every generated `LEISTUNGSNACHWEIS` task, regardless of which projects they lead.

The `leistungsnachweisEnabled` flag SHALL be read from the project snapshot at generation time. A change to the flag SHALL only affect subsequent generation runs; it SHALL NOT retroactively add or remove already-generated `LEISTUNGSNACHWEIS` tasks. The flag SHALL gate `LEISTUNGSNACHWEIS` only; `PROJECT_LEAD_REVIEW` and `ABRECHNUNG` generation SHALL be unaffected by it. Changes to who holds the project coordinator role SHALL NOT alter the eligible actors of already-generated tasks.

#### Scenario: Lead review is generated once per employee
- **WHEN** an active project has active assigned employees and at least one active lead
- **THEN** the system creates one `PROJECT_LEAD_REVIEW` task per active assigned employee with all active project leads as eligible actors

#### Scenario: Leistungsnachweis is generated once per employee on a billable project
- **WHEN** an active billable project has active assigned employees, at least one active lead, `leistungsnachweisEnabled` is true, and at least one active project coordinator exists
- **THEN** the system creates one `LEISTUNGSNACHWEIS` task per active assigned employee with all active project coordinators as eligible actors

#### Scenario: Project leads are not eligible on Leistungsnachweis
- **WHEN** the system creates a `LEISTUNGSNACHWEIS` task for a project whose lead does not hold the project coordinator role
- **THEN** that lead is not an eligible actor on the task

#### Scenario: A coordinator who leads the project is eligible once
- **WHEN** an active project coordinator is also an active lead of the project
- **THEN** the generated `LEISTUNGSNACHWEIS` tasks of that project have that coordinator as an eligible actor
- **THEN** the generated `PROJECT_LEAD_REVIEW` and `ABRECHNUNG` tasks of that project have that coordinator as an eligible actor in their lead capacity

#### Scenario: Several coordinators are all eligible
- **WHEN** two active project coordinators exist at generation time
- **THEN** every generated `LEISTUNGSNACHWEIS` task has both coordinators as eligible actors

#### Scenario: Inactive coordinator is not eligible
- **WHEN** a user holds the project coordinator role but is not active in the generated month
- **THEN** that user is not an eligible actor on the generated `LEISTUNGSNACHWEIS` tasks

#### Scenario: Leistungsnachweis is not generated when the project flag is disabled
- **WHEN** an active billable project has active assigned employees and at least one active lead but `leistungsnachweisEnabled` is false
- **THEN** the system does not create `LEISTUNGSNACHWEIS` tasks for that project
- **THEN** `PROJECT_LEAD_REVIEW` and `ABRECHNUNG` tasks are still generated for that project

#### Scenario: Leistungsnachweis is not generated when billable project has no active leads
- **WHEN** an active billable project has active assigned employees but no active leads
- **THEN** the system does not create `LEISTUNGSNACHWEIS` tasks for that project, even when active project coordinators exist

#### Scenario: Non-billable project does not generate Leistungsnachweis
- **WHEN** an active employee is assigned to a non-billable active project during month-end generation
- **THEN** the system does not create a `LEISTUNGSNACHWEIS` task for that assignment

#### Scenario: Disabling the flag does not remove existing tasks
- **WHEN** a `LEISTUNGSNACHWEIS` task already exists for a project month and the project's `leistungsnachweisEnabled` flag is set to false afterwards
- **THEN** the existing `LEISTUNGSNACHWEIS` task is not removed
- **THEN** the next generation run for that month does not create additional `LEISTUNGSNACHWEIS` tasks for that project

#### Scenario: Existing Leistungsnachweis tasks keep their eligible actors
- **WHEN** a `LEISTUNGSNACHWEIS` task was generated with project leads as eligible actors before project coordinators took over Leistungsnachweis
- **THEN** that task keeps its project leads as eligible actors
- **THEN** a later generation run for the same month does not create another `LEISTUNGSNACHWEIS` task for the same project and employee

#### Scenario: Abrechnung is generated once per billable project
- **WHEN** an active billable project has at least one active lead and at least one person assigned in the generated month
- **THEN** the system creates one `ABRECHNUNG` task for the project with all active project leads as eligible actors

#### Scenario: Abrechnung is generated when only the lead is assigned
- **WHEN** an active billable project has exactly one person assigned in the generated month, and that person is also its active lead
- **THEN** the system creates one `ABRECHNUNG` task for the project

#### Scenario: Abrechnung is not generated without any assignment
- **WHEN** an active billable project has at least one active lead but nobody assigned in the generated month
- **THEN** the system does not create an `ABRECHNUNG` task for the project
- **THEN** the system creates no other month-end task for the project either

#### Scenario: Assignment of an inactive person still counts for Abrechnung
- **WHEN** an active billable project has at least one active lead and its only assignment in the generated month belongs to a person who is not active in that month
- **THEN** the system creates one `ABRECHNUNG` task for the project
- **THEN** the system creates no employee-owned, `PROJECT_LEAD_REVIEW` or `LEISTUNGSNACHWEIS` task for that person

#### Scenario: Ended assignments stop Abrechnung from the following month
- **WHEN** all assignments of an active billable project end on 2026-11-30
- **THEN** generation for 2026-11 creates an `ABRECHNUNG` task for the project
- **THEN** generation for 2026-12 does not create an `ABRECHNUNG` task for the project

#### Scenario: Existing Abrechnung tasks are not removed
- **WHEN** an `ABRECHNUNG` task already exists for a project month and the project's assignments for that month are ended afterwards
- **THEN** the existing `ABRECHNUNG` task is not removed
