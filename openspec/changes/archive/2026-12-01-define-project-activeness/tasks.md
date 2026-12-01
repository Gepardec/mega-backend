# Tasks

## 1. Test coverage for the date-range rule

- [x] 1.1 Confirm that the existing partial-overlap test in `ProjectTest` (`isActiveIn_shouldTreatAnyOverlapWithMonthAsActive`) covers the "Project overlapping only part of a month is active in it" scenario, and verify by running `mvn test -Dtest=ProjectTest`
- [x] 1.2 Add `ProjectTest` cases for the "Boundary days count as overlap" scenario (start on the month's last day, end on the month's first day) and verify they pass with `mvn test -Dtest=ProjectTest`
- [x] 1.3 Add a `ProjectTest` case for the "Open-ended project stays active" scenario (no end date, checked for the start month and a much later month) and verify it passes with `mvn test -Dtest=ProjectTest`

## 2. Test coverage for ignoring ZEP status

- [x] 2.1 Add a `ZepProjectMapper` test showing that a ZEP project with a non-bookable status (e.g. id `gesperrt`, `bookable: false`) and no end date maps to a profile with no end date, so the status has no effect on the stored project. Verify the test passes
- [x] 2.2 Check that month-end generation tests already include an open-ended project generating tasks in a later month (covers "Locked project without end date stays active" from the generation side). If none does, add one to the generation service tests and verify it passes
- [x] 2.3 Check that a generation test covers a project with an end date in the previous month producing no tasks (covers "Setting an end date ends the project"). If none does, add one and verify it passes

## 3. Code hygiene

- [x] 3.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes
