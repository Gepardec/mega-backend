# Proposal

## Why

Month-end generation creates one `ABRECHNUNG` task for every active billable project that has an active lead, even when nobody is assigned to the project in that month. Some projects stay active in ZEP although the work on them has ended. An example is a project whose end date is fixed by an invoice for a multi-year service period. For these projects, ending the employee assignments in ZEP already removes all per-employee tasks, but the `ABRECHNUNG` task still appears every month. The product owner confirmed that a billable project with no assigned employees in a month needs no billing task in MEGA. Projects billed monthly without bookings, such as subscriptions, always have at least one person assigned, usually the project lead.

## What Changes

- `ABRECHNUNG` is generated only when at least one person is assigned to the project in ZEP during the generated month, in addition to the existing conditions (billable, at least one active lead).
- Every ZEP assignment that overlaps the month counts, including assignments of people who are no longer active in MEGA. A billing task is only skipped when ZEP has no assignment at all for that month. When unsure, the system creates a billing task rather than dropping one.
- Project activeness is unchanged, and so are the other task types. `EMPLOYEE_TIME_CHECK`, `PROJECT_LEAD_REVIEW` and `LEISTUNGSNACHWEIS` already depend on assignments.
- Tasks that were already generated are not touched (generation-time snapshot rule).

## Capabilities

### New Capabilities

_None._

### Modified Capabilities

- `monthend-task-generation`: the requirement "Generation creates project-owned month-end tasks with eligible leads" now generates `ABRECHNUNG` only when at least one person is assigned to the project in the generated month.

Reviewed and unaffected: `monthend-status-overview`, `monthend-task-completion`, `monthend-task-aggregate`, `monthend-rest-api` (they describe how existing `ABRECHNUNG` tasks behave, not when they are created), `monthend-self-service-preparation` (it prepares employee-owned tasks only).

## Impact

- **Code:** month-end generation and its planning step in the monthend bounded context. The generation run already fetches the ZEP assignments of each project for the month, so no extra ZEP calls are needed.
- **Behavior:** billable projects whose assignments have all ended stop receiving monthly `ABRECHNUNG` tasks from the next generation run on.
- **Process:** a project lead who wants to stop the remaining billing task on such a project ends all employee assignments in ZEP. Billing projects that should keep their monthly `ABRECHNUNG` need at least one assignment, typically the project lead.
