# Tasks

## 1. Project rules

- [x] 1.1 Add the `context` entry from design D3 to `openspec/config.yaml`. In `rules.specs`, replace "JSON field names are fine" in the scenario rule and add the class-name and REST-spec rules. Add `rules.design` and the new `rules.tasks` entry, keeping the existing entries. Verify that `openspec instructions specs --change openapi-contract-ssot --json`, and the same for `design` and `tasks`, return the new `context` and each artifact's new rules.

## 2. OpenAPI carries what the specs stop saying

- [x] 2.1 For every sentence the `user-rest-api`, `project-rest-api`, `monthend-rest-api` and `worktime-rest-api` deltas remove or reword, check that the OpenAPI contract states it: fields, `required`, `nullable`, enumerations. Where a removed sentence carried meaning beyond shape, add an OpenAPI `description` (design D5). Examples: `null` release date and Personio ID, `isExternal` derived from the ZEP username, clarification capability flags, nullable subject employee, warning `date` and `hours` being `null`. Verify with `mvn compile`: the generated interfaces and models are unchanged apart from Javadoc.

## 3. Conventions hold today

- [x] 3.1 Check each `rest-api-conventions` requirement against at least one endpoint per BC (monthend, worktime, expense, user, project) by reading the existing REST tests and adapters:
  - `401` without a token
  - `403` without the role
  - `400` for a malformed payroll month and for a missing required query parameter
  - `404` for an employee not active in the month (summary endpoints)
  - `null` fields present in the response

  Add a REST-Assured test where a convention is untested for a BC that has a matching endpoint. Verify with `mvn test`. Report any endpoint that deviates instead of changing its behaviour here.

## 4. Spec housekeeping

- [x] 4.1 Update the Purpose sections of `openspec/specs/monthend-rest-api/spec.md` (replace the `TBD` placeholder), `openspec/specs/worktime-rest-api/spec.md` and `openspec/specs/worktime-absences/spec.md`, so they describe behaviour and point to `rest-api-conventions` and the OpenAPI contract instead of naming the contract mechanics or internal classes. Verify with `openspec validate --specs --strict` and a search showing no class names in those Purpose sections.

## 5. Code hygiene

- [x] 5.1 Run `mvn package -Prewrite-check`. If it reports drift, run `mvn rewrite:run` and re-run the check until the build passes.
