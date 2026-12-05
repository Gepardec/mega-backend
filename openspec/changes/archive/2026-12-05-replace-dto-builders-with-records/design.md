# Design

## Context

See proposal.md for the motivation. Every affected DTO follows the same pattern today:

```
JSON --> Jackson --> Builder (private fields, @JsonProperty("employee_id"), @JsonIgnoreProperties)
                        |
                        v
         @JsonCreator Record(Builder b) --> this(b.id, b.employeeId, ...)
```

Constraints that shape the approach:

- The DTOs are only ever read from ZEP/Personio JSON. Nothing serializes them. The only DTO the code writes is `ZepEmployeeReleaseDateUpdate`, which has no builder.
- Adapters, MapStruct mappers and tests build the DTOs through their canonical constructors, which stay unchanged.
- The DTO tests read JSON with a plain `new ObjectMapper().registerModule(new JavaTimeModule())`, not with the Quarkus-configured mapper. A plain mapper fails on unknown properties by default.
- `zep-rest-integration` requires unknown fields in ZEP responses to be ignored.
- Five DTOs have a single component: `ZepBillingType`, `ZepLanguage`, `ZepSalutation`, `ZepProjectEmployeeType` and `ZepReceiptAttachment`. All five are read from JSON objects (e.g. `{"id": "de"}`), never from scalars.

## Goals / Non-Goals

**Goals:**
- Each DTO states its fields once, with its JSON mapping on the record components.
- The JSON each DTO accepts stays exactly the same, and a test checks that before and after the change.

**Non-Goals:**
- Renaming record components or changing field types (e.g. `int projectId` stays primitive).
- Changing the Quarkus Jackson configuration.
- Turning `Attribute<T>` (Personio) into a record. It has no builder, so it is outside this change.

## Decisions

### D1: Explicit `@JsonProperty` on record components, no naming strategy

Put each builder field's `@JsonProperty` (and `@JsonFormat`) on the matching record component. Leave out `@JsonProperty` where the JSON name equals the component name, because Jackson takes record component names as property names.

*Alternative:* `@JsonNaming(SnakeCaseStrategy.class)` on the record. Most names are snake_case, but several DTOs rename fields outright (`approval_date` → `releaseDate`, `receipt_type_id` → `receiptTypeName`, `employee_id` → `username`, `dynamic_393528` → `personalnummer`). Those would need `@JsonProperty` anyway, so each record would mix two mechanisms. One explicit rule is easier to read and review against the ZEP docs.

### D2: Keep `@JsonIgnoreProperties(ignoreUnknown = true)` on every record

Quarkus already turns off failing on unknown properties globally. Keeping the annotation still makes each DTO correct for any mapper, including the plain one in the DTO tests and full ZEP fixtures, and keeps the `zep-rest-integration` guarantee next to the type it protects.

*Alternative:* drop it and rely on the Quarkus default. That would break the existing DTO tests and tie a spec guarantee to global configuration.

### D3: Accept that the annotations now also apply to serialization

On a record component, `@JsonProperty` and `@JsonFormat` affect writing as well as reading. Before, the snake_case names lived only on the builder, so serializing a DTO would have produced camelCase. No DTO is serialized, so this has no effect. If one ever is, it now round-trips with the ZEP names, which is the less surprising behaviour.

### D4: No explicit `@JsonCreator` on single-component records

Jackson 2.22 treats a record's canonical constructor as properties-based, using the component names, so `{"id": "de"}` binds to `ZepLanguage(String id)` without annotations. Tests cover this (D5). If one of them binds in delegating mode (the whole JSON value as the argument), add `@JsonCreator(mode = JsonCreator.Mode.PROPERTIES)` to that record's canonical constructor. Don't add it everywhere up front.

### D5: Characterization tests first, against the current builder code

Before touching a DTO, add a deserialization test for every top-level DTO that has none:

| Test | Covers nested |
|---|---|
| `ZepAbsenceTest` | – |
| `ZepEmployeeTest` | `ZepSalutation`, `ZepLanguage` |
| `ZepEmploymentPeriodTest` | – |
| `ZepReceiptTest` | `@JsonFormat` date pattern, unknown `payment_method` value → `null` |
| `ZepReceiptAttachmentTest` | – |
| `ZepRegularWorkingTimesTest` | – |
| `PersonioEmployeeDtoTest` | `Attribute<T>`, the `dynamic_*` attribute names |

Already covered: `ZepAttendance` (incl. `ZepAttendanceDirectionOfTravel`), `ZepMeal`, `ZepProject` (incl. `ZepBillingType`), `ZepProjectTask` and `ZepProjectEmployee` (incl. `ZepProjectEmployeeType`). Each new test follows `ZepAttendanceTest`: an inline JSON text block with every mapped field and at least one unknown field, read with a plain `ObjectMapper` plus `JavaTimeModule`, compared with the expected record. The tests must pass on the builder version first. Afterwards they show that nothing changed.

Gap in that coverage: every fixture in `ZepAttendanceTest` has `"direction_of_travel": null`, so `ZepAttendanceDirectionOfTravel` is never actually read. `ZepAttendanceTest` gets one more case with a populated `direction_of_travel` object.

## Risks / Trade-offs

- [A JSON name gets lost or mistyped while moving annotations] → D5 tests list every mapped field and run before and after.
- [A single-component record binds in delegating mode] → caught by the parent DTO tests. Fix it per D4.
- [`ZepAbsence`'s builder has a `type` field that never reached the record] → it is dropped. `ignoreUnknown` keeps the incoming `type` field from failing, and the `ZepAbsenceTest` JSON includes it.
- [The JSON fixtures may not match what ZEP really sends] → the tests pin today's behaviour, not ZEP's. They don't claim more than that.
