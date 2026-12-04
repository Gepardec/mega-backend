# Tasks

## 1. Split GetActiveUsersUseCase by intent

- [x] 1.1 Add `GetUsersActiveInMonthUseCase` (`execute(YearMonth)`) and `GetUsersActiveInMonthService` in the `user` topic. Move the sort order shared with `GetActiveUsersService` into one helper (design D2). Cover it with `GetUsersActiveInMonthServiceTest`. Verify with `mvn test -Dtest=GetUsersActiveInMonthServiceTest`.
- [x] 1.2 Reduce `GetActiveUsersUseCase` to `execute()` (previous month, derived from the injected `Clock`). Update `GetActiveUsersService` to query the repository directly without calling the new use case, and update `GetActiveUsersServiceTest`. Verify with `mvn test -Dtest=GetActiveUsersServiceTest`.
- [x] 1.3 Switch `AbsentEmployeeMonthEndScheduler` to `GetUsersActiveInMonthUseCase` and `UserResource` to `GetActiveUsersUseCase.execute()`. Update their tests. Verify with `mvn test -Dtest='AbsentEmployeeMonthEndSchedulerTest,UserResourceTest'`.

## 2. Remove the SourceSystem overload from CreateMonthEndClarificationUseCase

- [x] 2.1 Replace the default and 6-argument `create` methods with a single `execute(month, projectId, subjectEmployeeId, actorId, text)`. Have `CreateMonthEndClarificationService` set `SourceSystem.MEGA` itself (design D3), and update `MonthEndResource` and the affected tests. Verify with `mvn test -Dtest='CreateMonthEndClarificationServiceTest,MonthEndResourceTest'` and confirm that clarifications created through the API still have source MEGA.

## 3. Rename the remaining use case methods to execute

- [x] 3.1 Rename the single method of every other `*UseCase` interface in the `expense`, `monthend` and `notification` topics to `execute`. Use IDE rename refactoring so implementations, inbound adapters and tests follow. Verify with `mvn test` passing for these topics.
- [x] 3.2 Do the same for the `project`, `user` and `worktime` topics. Verify with `mvn test`.
- [x] 3.3 Grep `application/port/inbound` for any method name other than `execute`, and confirm none is left.

## 4. Enforce the convention with ArchUnit

- [x] 4.1 In `HexagonalArchitectureTest`, add a rule that every interface in `..hexagon..application..port..inbound..` declares exactly one non-static, non-default method named `execute` (design D4.1). Verify that the rule fails when an extra method is temporarily added to a port, and that it passes on the code.
- [x] 4.2 Add a rule that every class implementing a `*UseCase` interface has `execute` as its only public non-synthetic, non-bridge method (design D4.2). Verify that the rule fails when an extra public method is temporarily added to a service, and that it passes on the code. Run `mvn test -Dtest=HexagonalArchitectureTest`.
- [x] 4.3 Extend rule 4 (Ports) in `AGENTS.md` to say that every use case has a single `execute` method and that a second intent becomes its own use case. Verify by checking that the wording matches the new tests.

## 5. Code hygiene

- [x] 5.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and re-run the check until the build passes.
