# Proposal

## Why

Month-end generation, clarifications, preparation and worktime all rely on whether a project is "active" in a month. That rule exists only in code, and no spec states it. The rule came into question because open-ended projects that are finished in practice keep generating month-end tasks for their leads.

We looked at using the ZEP project status (e.g. "gesperrt", not bookable) as an extra activeness signal and decided against it. The status says a project is locked now, but not when the work stopped. A locked project would then either lose the tasks for its final month, if it counts as inactive immediately, or keep tasks for a month nobody booked in, if it stays active during the month it was locked. Getting this right would mean reconstructing the end date from booking history. The project end date already expresses exactly that and is respected everywhere. Project leads are the ones affected by the extra tasks, and they can set the end date in ZEP themselves. This change writes the existing rule into the specs, so the decision and its reasoning are kept.

## What Changes

- Specify that a project is active in a month exactly when its start/end date range overlaps that month, with an open end date meaning "still running".
- Specify that the ZEP project status does not influence activeness. Ending a project is done by setting its end date in ZEP.
- No behavior change: the system already works this way. Implementation work is limited to making sure tests cover the specified scenarios.

**Known exception:** some projects cannot get an earlier end date in ZEP because an invoice fixes their service period. One example is a subscription invoiced in advance for 2025 to 2028: ZEP does not allow its project an end date before about 2028-01-31. These projects deliberately stay active until that date. To limit the extra tasks, the project's employee assignments are ended in ZEP. That removes all per-employee month-end tasks, and the remaining monthly billing task is accepted. A MEGA-managed end date was considered and rejected for now: subscriptions are now billed monthly, so this case should not come up again. It becomes worth building only if such projects turn out to be more frequent.

## Capabilities

### New Capabilities

_None._

### Modified Capabilities

- `project-aggregate`: adds a requirement defining when a project counts as active in a month and stating that the ZEP project status is not part of that rule.

Reviewed and unaffected: `project-sync` (ZEP status keeps being ignored during sync, and no requirement mentions it), `project-rest-api` (the Leistungsnachweis settings list already filters by end date on its own terms), `project-leads-sync`.

## Impact

- **Code:** none expected. The project's activeness check already matches the new requirement. Tests may be added for the open-ended case and for the boundary days of a month.
- **Consumers of the rule (unchanged):** month-end task generation, clarifications created from ZEP mails, premature month-end preparation, month-end project context, and worktime project lookups.
- **Process:** project leads have to set an end date in ZEP when a project ends. Locking the project alone does not stop month-end tasks. This is communicated outside the system.
