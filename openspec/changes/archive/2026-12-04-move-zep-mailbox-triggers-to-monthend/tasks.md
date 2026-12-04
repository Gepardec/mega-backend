# Tasks

Write tests following the `java-junit` skill and the AGENTS.md conventions (Instancio, setting only the fields under test).

## 1. ZEP mail import endpoint

- [x] 1.1 Add `POST /monthend/zep-mails/import` to `src/main/resources/openapi` from the contract sketch in design decision 1: `Cron` tag, `mega-cron` security, no body, `204`, `403`, `500`. Verify by running `mvn generate-sources` and checking that the generated `CronApi` has the new method with no parameters and matches the sketch.
- [x] 1.2 Implement the method in `MonthEndCronResource` with method-level `@RolesAllowed("mega-cron:mail")`, calling `CreateClarificationFromZepMailUseCase.create()` and returning `204`. Extend `MonthEndCronResourceTest` to cover: `mega-cron:mail` gets `204` and the use case is invoked; `mega-cron:sync` only gets `403`; and `generateMonthEndTasks` is still rejected for `mega-cron:mail` only.

## 2. Mailbox watch inside the hexagon

- [x] 2.1 Add `ZepMailboxWatchPort` (`void watch()`) in `monthend/application/port/outbound`, plus `WatchZepMailboxUseCase` and `WatchZepMailboxService` (design decision 3). Verify with `WatchZepMailboxServiceTest`: the service calls the port once and propagates its exception.
- [x] 2.2 Add `GmailZepMailboxWatchAdapter` in `shared/adapter/outbound/mail`, porting the watch request from `GmailServiceImpl`: delegated read-only credentials, `INCLUDE` label filter, topic, constructor `@ConfigProperty` injection, failures rethrown unchecked (design decisions 4–5). Verify that the application starts in `mvn quarkus:dev` with the bean resolved, and that `mvn test` passes.
- [x] 2.3 Add `ZepMailboxWatchScheduler` in `monthend/adapter/inbound` with the prod-only startup observer and the daily 06:00 `@Scheduled` (existing identity and cron), both catching and logging failures. Verify with `ZepMailboxWatchSchedulerTest`: the startup trigger calls the use case only when the prod profile is active; the daily trigger calls it; a use-case exception is logged and not rethrown by either trigger.

## 3. Remove the legacy triggers and Gmail service

- [x] 3.1 Delete `rest/api/MailResource`, `rest/impl/MailResourceImpl`, `rest/api/WatchInboxResource`, `rest/impl/WatchInboxResourceImpl`, `service/api/GmailService`, `service/impl/GmailServiceImpl` (and the empty `service` package), `application/schedule/MailSchedules`, `application/producer/GoogleCredentialsProducer`, `application/configuration/GoogleCloudConfig`, and `watchGmailInbox` in `LifecycleObserver`. Verify that `grep -rE "GmailService|MailResource|WatchInboxResource|MailSchedules|GoogleCloudConfig|GoogleCredentialsProducer|retrieve-zep-mails|watch-inbox" src/` returns nothing and that `mvn test` passes.
- [x] 3.2 Add `com.google.api.services.gmail..`, `com.google.api.client..` and `com.google.auth..` to `thirdPartyIntegrationsOnlyInSharedOutboundAdapter` in `HexagonalArchitectureTest`, and update its `because` text to name Gmail. Verify that `mvn test -Dtest=HexagonalArchitectureTest` passes.

## 4. Code hygiene

- [x] 4.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and repeat the check until the build passes.
