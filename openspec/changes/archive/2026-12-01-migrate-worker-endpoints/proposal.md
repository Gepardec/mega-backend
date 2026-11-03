# Proposal

## Why

The employee dashboard in the v2 frontend still reads five of its widgets from the legacy `/worker/*` endpoints (`WorkerResource`). These endpoints sit outside the hexagon, mix ZEP, Personio and calendar logic in one REST class, and carry several calculation bugs (truncated part-time hours, absences ignored across month boundaries, unapproved absences counted as absent). Moving them into the bounded contexts that own the data lets us delete the legacy worker path and the legacy services that exist only for it.

## What Changes

- **New `expense` bounded context** with a receipt summary for the authenticated employee and payroll month: number of receipts, split into privately and company paid, whether any receipt lacks an attachment, and whether the employee holds a company credit card. Exposed at `GET /expenses/receipt-summary/{payrollMonth}` under a new `Expense` OpenAPI tag.
- **New worktime endpoints** (tag `WorkTime`, EMPLOYEE role, actor from authentication):
  - `GET /worktime/absence-summary/{payrollMonth}`: approved absence days per absence type, doctor-visit hours, and available vacation days.
  - `GET /worktime/office-day-summary/{payrollMonth}`: office days, home-office days, and Fridays in the office.
  - `GET /worktime/hours-summary/{payrollMonth}`: total hours, billable hours, billable percentage, and overtime.
- **New user endpoint** `GET /users/me/leaders`: the authenticated employee's internal project lead and guild lead from Personio.
- Each dashboard widget is served by exactly one endpoint whose response holds everything that widget shows. Data owned by another bounded context (Personio facts, regular working times) is obtained through outbound ports.
- The worktime absence model records whether an absence is approved. Existing consumers keep their current behaviour; the new summaries count approved absences only.
- Calculation fixes compared with the legacy endpoints (see design): fractional regular working hours are honoured, absences spanning a month boundary count inside the month, overlapping absences count once per day, weekend work counts towards overtime, and the employee's own working weekdays and employment start are used instead of the plain calendar.
- **BREAKING**: `GET /worker/bills`, `/worker/projects`, `/worker/absences`, `/worker/officedays`, `/worker/leaders` and `/worker/attendances` are removed, together with the legacy services, DTOs and mappers that only these endpoints use. `/worker/projects` has no replacement; the v2 frontend does not use it and the work time report already covers it. Response shapes change; the v2 frontend is the only consumer and switches to the new endpoints.

## Capabilities

### New Capabilities
- `expense-receipt-summary`: monthly receipt summary for an employee, derived from ZEP receipts and the employee's company credit card flag.
- `expense-rest-api`: REST exposure of the expense bounded context (receipt summary endpoint, roles, actor resolution, error responses). Response shapes live in the OpenAPI contract.
- `worktime-absence-summary`: monthly absence summary per absence type, including doctor-visit hours and available vacation days.
- `worktime-office-day-summary`: monthly office-day, home-office-day and Friday-in-office counts derived from expected working days and approved absences.
- `worktime-hours-summary`: monthly total, billable and overtime hours, including the overtime target derived from regular working times and absences.

### Modified Capabilities
- `worktime-absences`: absences carry an approval flag.
- `worktime-rest-api`: adds the absence summary, office-day summary and hours summary endpoints.
- `user-rest-api`: adds the authenticated employee's leaders endpoint.

## Impact

- **API**: three new worktime paths, one new user path, a new `expense` path file and `Expense` tag in the bundled OpenAPI contract; the `/worker/*` paths disappear. The OpenAPI contract is the source of truth for paths and response shapes; design.md (D10) sketches the contract changes for review, and the specs no longer list response fields.
- **Code**:
  - new `hexagon/expense` package
  - new use cases and adapters in `hexagon/worktime` and `hexagon/user`
  - the user BC's Personio port gains profile and vacation-balance lookups, which worktime and expense reach through their own outbound ports
  - the worktime expected-working-days port gains per-day expected hours
- **Removed legacy code**:
  - `WorkerResource`, `WorkerResourceImpl`, their DTOs and mappers
  - `MonthlyReportService`
  - `PersonioEmployeesService`
  - the receipt, project-summary, doctor-time and billable paths in the ZEP services
  - helpers only used by those paths
- **External systems**: no new integrations. The existing ZEP receipt REST client and the Personio employee client are reused.
- **Frontend**: the v2 frontend must switch its worker API service to the new endpoints. This is outside this repository.
