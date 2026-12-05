# Tasks

## 1. Planning rule for ABRECHNUNG

- [x] 1.1 Extend `MonthEndTaskPlanningService.planProjectTasks` with a flag saying whether the project has any assignment in the month, counted before the list is filtered to active users. Create `ABRECHNUNG` only when the project is billable, has at least one active lead, and the flag is set. Verify with `mvn test -Dtest=MonthEndTaskPlanningServiceTest`
- [x] 1.2 Add `MonthEndTaskPlanningServiceTest` cases for "Abrechnung is not generated without any assignment", "Abrechnung is generated when only the lead is assigned" and "Assignment of an inactive person still counts for Abrechnung" (flag set, no active assigned users → only `ABRECHNUNG`). Adapt existing cases to pass the flag, and verify the test class passes

## 2. Generation wiring

- [x] 2.1 In `GenerateMonthEndTasksService`, derive the flag from the raw usernames returned by `MonthEndProjectAssignmentPort.findAssignedUsernames` (non-empty), before they are mapped to active users, and pass it to the planning step. Verify with `mvn test -Dtest=GenerateMonthEndTasksServiceTest`
- [x] 2.2 Add `GenerateMonthEndTasksServiceTest` cases: a billable project with an active lead and no assignments gets no tasks; a billable project whose only assignee is not an active user gets exactly one `ABRECHNUNG`; an existing `ABRECHNUNG` for the month is not removed when a rerun finds no assignments. Verify the test class passes

## 3. Code hygiene

- [x] 3.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes
